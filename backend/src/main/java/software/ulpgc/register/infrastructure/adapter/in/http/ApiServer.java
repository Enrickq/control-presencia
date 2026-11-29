package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.Javalin;

import java.util.Map;

public final class ApiServer {

    private ApiServer() {
    }

    public static Javalin create(PunchHandlers punches, AdministrationHandlers administration,
                                 HolidayHandlers holidays, AttendanceHandlers attendance) {
        return Javalin.create(config -> {
            var routes = config.routes;
            routes.get("/api/v1/health", ctx -> ctx.json(Map.of("status", "UP")));
            routes.post("/api/v1/punches", punches::create);
            routes.get("/api/v1/punches", punches::list);
            routes.get("/api/v1/attendance", attendance::getDaily);
            routes.post("/api/v1/employees", administration::createEmployee);
            routes.get("/api/v1/employees/{id}", administration::getEmployee);
            routes.get("/api/v1/employees/{id}/assignments", administration::getAssignments);
            routes.post("/api/v1/schedules", administration::createSchedule);
            routes.get("/api/v1/schedules/{id}", administration::getSchedule);
            routes.post("/api/v1/assignments", administration::createAssignment);
            routes.post("/api/v1/holidays", holidays::create);
            routes.get("/api/v1/holidays", holidays::list);
            HttpErrors.register(routes);
        });
    }
}
