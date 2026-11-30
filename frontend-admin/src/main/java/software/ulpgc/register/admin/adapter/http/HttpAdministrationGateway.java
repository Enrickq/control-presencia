package software.ulpgc.register.admin.adapter.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import software.ulpgc.register.admin.model.Forms.*;
import software.ulpgc.register.admin.port.AdministrationGateway;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

public final class HttpAdministrationGateway implements AdministrationGateway {
    private final URI api;
    record Reply(int statusCode, String body) {}
    private final Function<HttpRequest, CompletableFuture<Reply>> exchange;
    private final ObjectMapper json = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL);

    public HttpAdministrationGateway(URI base, HttpClient client) {
        this(base, request -> client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(response -> new Reply(response.statusCode(), response.body())));
    }

    HttpAdministrationGateway(URI base, Function<HttpRequest, CompletableFuture<Reply>> exchange) {
        if (!("http".equalsIgnoreCase(base.getScheme()) || "https".equalsIgnoreCase(base.getScheme()))
                || base.getHost() == null || base.getUserInfo() != null || base.getQuery() != null
                || base.getFragment() != null || base.getPort() == 0 || base.getPort() > 65535) {
            throw new IllegalArgumentException("Introduce una URL HTTP o HTTPS válida.");
        }
        this.api = URI.create(base.toASCIIString().replaceAll("/+$", "") + "/api/v1/");
        this.exchange = exchange;
    }

    public CompletableFuture<Void> createEmployee(Employee employee) {
        return post("employees", employee, Map.of("id", employee.id(), "name", employee.name()));
    }

    public CompletableFuture<Void> createSchedule(Schedule schedule) {
        return post("schedules", schedule, Map.of("id", schedule.id(), "type", schedule.type()));
    }

    public CompletableFuture<Void> assign(Assignment assignment) {
        return post("assignments", assignment, Map.of("employeeId", assignment.employeeId(),
                "scheduleId", assignment.scheduleId(), "validFrom", assignment.validFrom(), "validThrough", assignment.validThrough()));
    }

    public CompletableFuture<Void> createHoliday(Holiday holiday) {
        return post("holidays", holiday, Map.of("date", holiday.date(), "name", holiday.name()));
    }

    public CompletableFuture<Void> rename(Rename rename) {
        return send(() -> request("PUT", "employees/" + segment(rename.employeeId()), Map.of("name", rename.name())), 200,
                Map.of("id", rename.employeeId(), "name", rename.name()));
    }

    public CompletableFuture<Void> endAssignment(EndAssignment end) {
        return send(() -> request("PATCH", "employees/" + segment(end.employeeId()) + "/assignments/" + end.validFrom(),
                Map.of("validThrough", end.validThrough())), 200,
                Map.of("employeeId", end.employeeId(), "validFrom", end.validFrom(), "validThrough", end.validThrough()));
    }

    public CompletableFuture<List<Change>> changes() {
        HttpRequest request = HttpRequest.newBuilder(api.resolve("changes")).timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json").GET().build();
        return exchange.apply(request)
                .exceptionally(error -> { throw new IllegalStateException("No se pudo leer el historial. Comprueba la conexión.", error); })
                .thenApply(reply -> {
            if (reply.statusCode() != 200) throw new IllegalStateException(errorMessage(reply));
            try {
                return List.of(json.readValue(reply.body(), Change[].class));
            } catch (JsonProcessingException error) {
                throw new IllegalStateException("El servidor ha enviado un historial ilegible.", error);
            }
        });
    }

    private CompletableFuture<Void> post(String resource, Object value, Map<String, String> expected) {
        return send(() -> request("POST", resource, value), 201, expected);
    }

    private HttpRequest request(String method, String resource, Object value) {
        try {
            return HttpRequest.newBuilder(api.resolve(resource))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json; charset=UTF-8").header("Accept", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(value))).build();
        } catch (JsonProcessingException error) {
            throw new IllegalArgumentException("No se pudo preparar el formulario.", error);
        }
    }

    private CompletableFuture<Void> send(Supplier<HttpRequest> request, int status, Map<String, String> expected) {
        HttpRequest built;
        try {
            built = request.get();
        } catch (IllegalArgumentException error) {
            return CompletableFuture.failedFuture(error);
        }
        return exchange.apply(built)
                .exceptionally(error -> { throw new IllegalStateException(
                        "Sin confirmación del servidor. Comprueba la conexión y los datos antes de repetir.", error); })
                .thenAccept(reply -> {
                    if (reply.statusCode() != status) throw new IllegalStateException(errorMessage(reply));
                    if (!confirms(reply.body(), expected)) throw new IllegalStateException(
                            "La respuesta no confirma los datos enviados. Compruébalos antes de repetir.");
                });
    }

    private static String segment(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private boolean confirms(String body, Map<String, String> expected) {
        try {
            var document = json.readTree(body);
            return document != null && expected.entrySet().stream().allMatch(field ->
                    field.getValue().equals(document.path(field.getKey()).textValue()));
        } catch (JsonProcessingException error) {
            return false;
        }
    }

    private String errorMessage(Reply reply) {
        String reason = "";
        try {
            var body = json.readTree(reply.body());
            if (body != null) reason = body.path("message").asText("");
        } catch (JsonProcessingException ignored) {
            reason = "";
        }
        return ServerMessages.translate(reason) + " (HTTP " + reply.statusCode() + ")";
    }
}
