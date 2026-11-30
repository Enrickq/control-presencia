package software.ulpgc.register.query.adapter.http;

import software.ulpgc.register.query.model.*;
import software.ulpgc.register.query.port.AttendanceGateway;
import software.ulpgc.register.query.port.QueryException;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class HttpAttendanceGateway implements AttendanceGateway {
    record Reply(int status, String body) { }

    private final AttendanceJson json = new AttendanceJson();
    private final URI api;
    private final Function<HttpRequest, CompletableFuture<Reply>> exchange;

    public HttpAttendanceGateway(URI base, HttpClient client) {
        this(base, request -> client.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(response -> new Reply(response.statusCode(), response.body())));
    }

    HttpAttendanceGateway(URI base, Function<HttpRequest, CompletableFuture<Reply>> exchange) {
        this.api = URI.create(base.toASCIIString().replaceAll("/+$", "") + "/api/v1/");
        this.exchange = exchange;
    }

    @Override
    public CompletableFuture<DailyIndicators> attendance(DayQuery query) {
        return get("attendance", query, query.date()).thenApply(json::indicators);
    }

    @Override
    public CompletableFuture<List<Punch>> punches(DayQuery query, LocalDate through) {
        return get("punches", query, through).thenApply(json::punches);
    }

    private CompletableFuture<String> get(String resource, DayQuery query, LocalDate through) {
        String employee = URLEncoder.encode(query.employeeId(), StandardCharsets.UTF_8);
        String dates = query.date().equals(through) ? "&date=" + query.date() : "&from=" + query.date() + "&to=" + through;
        URI uri = api.resolve(resource + "?employeeId=" + employee + dates);
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json").GET().build();
        return exchange.apply(request).exceptionally(error -> {
            throw new QueryException("No se ha recibido respuesta. Comprueba la conexión con el servidor.", error);
        }).thenApply(response -> {
            if (response.status() != 200) throw json.httpError(response.status(), response.body());
            return response.body();
        });
    }
}
