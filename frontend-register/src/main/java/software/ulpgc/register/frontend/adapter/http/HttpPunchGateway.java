package software.ulpgc.register.frontend.adapter.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import software.ulpgc.register.frontend.model.PunchData;
import software.ulpgc.register.frontend.model.PunchReceipt;
import software.ulpgc.register.frontend.model.PunchType;
import software.ulpgc.register.frontend.port.PunchException;
import software.ulpgc.register.frontend.port.PresenceGateway;
import software.ulpgc.register.frontend.port.PunchGateway;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static software.ulpgc.register.frontend.port.PunchException.Kind.*;

public final class HttpPunchGateway implements PunchGateway, PresenceGateway, AutoCloseable {
    private static final String UNCERTAIN =
            "No se puede confirmar el fichaje. Consulta los registros antes de repetirlo.";
    private final ObjectMapper mapper = new ObjectMapper();
    private final URI endpoint;
    private final HttpClient client;
    private final Duration timeout;

    public HttpPunchGateway(URI baseUri) {
        this(baseUri, Duration.ofSeconds(10));
    }

    public HttpPunchGateway(URI baseUri, Duration timeout) {
        this.endpoint = URI.create(baseUri.toString().replaceAll("/+$", "") + "/api/v1/punches");
        this.timeout = timeout;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    }

    @Override
    public CompletableFuture<PunchReceipt> register(PunchData punch) {
        try {
            return client.sendAsync(request(mapper.writeValueAsString(punch)), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                    .exceptionally(error -> {
                        throw new PunchException(UNAVAILABLE, "No se ha recibido una respuesta del servidor. " + UNCERTAIN, error);
                    })
                    .thenApply(this::confirmedReceipt);
        } catch (JsonProcessingException error) {
            return CompletableFuture.failedFuture(new PunchException(BAD_REQUEST,
                    "No se pudo preparar la petición. El fichaje no se ha enviado.", error));
        }
    }

    private HttpRequest request(String body) {
        return HttpRequest.newBuilder(endpoint)
                .timeout(timeout)
                .header("Content-Type", "application/json; charset=UTF-8")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
    }

    @Override
    public CompletableFuture<Optional<PunchReceipt>> lastPunch(String employeeId) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        URI uri = URI.create(endpoint + "?employeeId=" + URLEncoder.encode(employeeId, StandardCharsets.UTF_8)
                + "&from=" + today.minusDays(1) + "&to=" + today);
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(timeout).header("Accept", "application/json").GET().build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .exceptionally(error -> {
                    throw new PunchException(UNAVAILABLE, "No se ha podido consultar el estado actual. Comprueba la conexión.", error);
                })
                .thenApply(response -> {
                    if (response.statusCode() != 200) throw failure(response);
                    return last(response.body());
                });
    }

    private Optional<PunchReceipt> last(String body) {
        try {
            JsonNode rows = mapper.readTree(body);
            return rows.isEmpty() ? Optional.empty() : Optional.of(receiptOf(rows.get(rows.size() - 1)));
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException error) {
            throw new PunchException(INVALID_RESPONSE, "La respuesta del servidor no es válida.", error);
        }
    }

    private PunchReceipt confirmedReceipt(HttpResponse<String> response) {
        if (response.statusCode() != 201) throw failure(response);
        try {
            return receiptOf(mapper.readTree(response.body()));
        } catch (IOException | IllegalArgumentException | java.time.DateTimeException error) {
            throw new PunchException(INVALID_RESPONSE,
                    "La respuesta del servidor no es válida. " + UNCERTAIN, error);
        }
    }

    private static PunchReceipt receiptOf(JsonNode json) {
        return new PunchReceipt(text(json, "employeeId"), text(json, "placeId"),
                PunchType.valueOf(text(json, "type")), Instant.parse(text(json, "timestamp")));
    }

    private static String text(JsonNode json, String field) {
        JsonNode value = json.get(field);
        if (value == null || !value.isTextual()) throw new IllegalArgumentException("Falta el campo " + field);
        return value.textValue();
    }

    private PunchException failure(HttpResponse<String> response) {
        int status = response.statusCode();
        return switch (status) {
            case 400 -> new PunchException(BAD_REQUEST, "Employee does not exist".equals(serverMessage(response.body()))
                    ? "El empleado no está registrado. Créalo en Administración antes de fichar."
                    : "El servidor ha rechazado los datos. Revisa el empleado, el centro y el tipo de fichaje.");
            case 409 -> new PunchException(CONFLICT, conflictMessage(serverMessage(response.body())));
            default -> new PunchException(status >= 500 ? SERVER_ERROR : INVALID_RESPONSE,
                    "El servidor ha respondido con HTTP " + status + ". " + UNCERTAIN);
        };
    }

    private String serverMessage(String body) {
        try {
            return text(mapper.readTree(body), "message");
        } catch (IOException | IllegalArgumentException error) {
            return "";
        }
    }

    private String conflictMessage(String message) {
        return switch (message) {
            case "Employee is already checked in" ->
                    "Ya hay una entrada abierta para este empleado. Registra una salida antes de volver a entrar.";
            case "Cannot check out without a previous entry" ->
                    "No hay una entrada abierta para este empleado. Registra primero una entrada.";
            default -> "El fichaje entra en conflicto con los registros anteriores. Consulta la secuencia de entradas y salidas.";
        };
    }

    @Override
    public void close() {
        client.shutdown();
    }
}
