package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.register.application.port.in.HolidayCalendarQuery;
import software.ulpgc.register.application.port.in.RegisterHolidayCommand;
import software.ulpgc.register.domain.model.calendar.Holiday;

import java.time.LocalDate;
import java.util.Objects;

import static software.ulpgc.register.infrastructure.adapter.in.http.RequestFields.required;

public record HolidayHandlers(RegisterHolidayCommand register, HolidayCalendarQuery calendar) implements RouteGroup {

    public HolidayHandlers {
        Objects.requireNonNull(register);
        Objects.requireNonNull(calendar);
    }

    @Override
    public void addTo(RoutesConfig routes) {
        routes.post("/api/v1/holidays", this::create);
        routes.get("/api/v1/holidays", this::list);
    }

    public void create(Context ctx) {
        HolidayDto request = ctx.bodyAsClass(HolidayDto.class);
        if (request == null) throw new IllegalArgumentException("Holiday body is required");
        Holiday saved = register.execute(new Holiday(LocalDate.parse(required(request.date(), "date")), request.name()));
        ctx.status(201);
        ctx.json(toDto(saved));
    }

    public void list(Context ctx) {
        ctx.json(calendar.execute().stream().map(HolidayHandlers::toDto).toList());
    }

    private static HolidayDto toDto(Holiday holiday) {
        return new HolidayDto(holiday.date().toString(), holiday.name());
    }
}
