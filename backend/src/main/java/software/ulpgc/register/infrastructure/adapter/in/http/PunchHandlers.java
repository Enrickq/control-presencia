package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.register.application.port.in.RegisterPunchCommand;
import software.ulpgc.register.application.port.in.TrackingEventsQuery;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.Place;
import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.TrackingEvent;
import software.ulpgc.register.domain.model.TrackingType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static software.ulpgc.register.infrastructure.adapter.in.http.RequestFields.identifier;
import static software.ulpgc.register.infrastructure.adapter.in.http.RequestFields.required;

public record PunchHandlers(RegisterPunchCommand register, TrackingEventsQuery query) implements RouteGroup {

    public PunchHandlers {
        Objects.requireNonNull(register);
        Objects.requireNonNull(query);
    }

    @Override
    public void addTo(RoutesConfig routes) {
        routes.post("/api/v1/punches", this::create);
        routes.get("/api/v1/punches", this::list);
    }

    public void create(Context ctx) {
        TrackingEvent event = eventFrom(ctx.bodyAsClass(PunchRequest.class));
        register.execute(event);
        ctx.status(201);
        ctx.json(new PunchResponse(event.employee().id(), event.place().id(), typeName(event.type()), event.ts().toString()));
    }

    public void list(Context ctx) {
        String employeeId = identifier(ctx.queryParam("employeeId"), "employeeId");
        ctx.json(eventsOf(employeeId, ctx).stream().map(PunchHandlers::toResponse).toList());
    }

    private List<StoredTrackingEvent> eventsOf(String employeeId, Context ctx) {
        String date = ctx.queryParam("date");
        String from = ctx.queryParam("from");
        String through = ctx.queryParam("to");
        if (date != null && (from != null || through != null)) {
            throw new IllegalArgumentException("Use date or from and to");
        }
        return date != null
                ? query.execute(LocalDate.parse(required(date, "date")), employeeId)
                : query.execute(LocalDate.parse(required(from, "from")), LocalDate.parse(required(through, "to")), employeeId);
    }

    private static TrackingEvent eventFrom(PunchRequest request) {
        if (request == null) throw new IllegalArgumentException("Request body is required");
        return new TrackingEvent(
                Instant.now(),
                new Employee(identifier(request.employeeId(), "employeeId"), required(request.employeeName(), "employeeName")),
                new Place(identifier(request.placeId(), "placeId"), required(request.placeName(), "placeName")),
                typeOf(request.type())
        );
    }

    private static TrackingType typeOf(String value) {
        return switch (required(value, "type").toUpperCase(Locale.ROOT)) {
            case "IN" -> TrackingType.In;
            case "OUT" -> TrackingType.Out;
            default -> throw new IllegalArgumentException("type must be IN or OUT");
        };
    }

    private static String typeName(TrackingType type) {
        return type.name().toUpperCase(Locale.ROOT);
    }

    private static PunchResponse toResponse(StoredTrackingEvent event) {
        return new PunchResponse(event.employeeId(), event.placeId(), typeName(event.type()), event.ts().toString());
    }
}
