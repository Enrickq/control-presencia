package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.register.application.port.in.AttendanceReportQuery;
import software.ulpgc.register.domain.model.attendance.AttendanceSummary;

import software.ulpgc.register.domain.model.attendance.AttendanceIncident;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static software.ulpgc.register.infrastructure.adapter.in.http.RequestFields.required;

public record AttendanceHandlers(
        AttendanceReportQuery reports
) implements RouteGroup {

    public AttendanceHandlers {
        Objects.requireNonNull(reports);
    }

    @Override
    public void addTo(RoutesConfig routes) {
        routes.get("/api/v1/attendance", this::getDaily);
    }

    public void getDaily(Context ctx) {
        String employeeId = required(ctx.queryParam("employeeId"), "employeeId");
        LocalDate date = LocalDate.parse(required(ctx.queryParam("date"), "date"));
        ctx.json(response(reports.execute(employeeId, date)));
    }

    private static AttendanceResponse response(AttendanceSummary summary) {
        return new AttendanceResponse(summary.employeeId(), summary.date().toString(), summary.expectedMinutes(),
                summary.workedMinutes(), summary.lateMinutes(), summary.earlyMinutes(), summary.balanceMinutes(),
                summary.status().name(), summary.incidents());
    }

    private record AttendanceResponse(
            String employeeId,
            String date,
            long expectedMinutes,
            long workedMinutes,
            long lateMinutes,
            long earlyMinutes,
            long balanceMinutes,
            String status,
            List<AttendanceIncident> incidents
    ) {
    }
}
