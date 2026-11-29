package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import io.javalin.http.NotFoundResponse;
import software.ulpgc.register.application.port.in.AdministrationQuery;
import software.ulpgc.register.application.port.in.AssignScheduleCommand;
import software.ulpgc.register.application.port.in.RegisterEmployeeCommand;
import software.ulpgc.register.application.port.in.RegisterScheduleCommand;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Objects;

import static software.ulpgc.register.infrastructure.adapter.in.http.RequestFields.required;

public record AdministrationHandlers(
        RegisterEmployeeCommand registerEmployee,
        RegisterScheduleCommand registerSchedule,
        AssignScheduleCommand assignSchedule,
        AdministrationQuery query
) implements RouteGroup {

    public AdministrationHandlers {
        Objects.requireNonNull(registerEmployee);
        Objects.requireNonNull(registerSchedule);
        Objects.requireNonNull(assignSchedule);
        Objects.requireNonNull(query);
    }

    @Override
    public void addTo(RoutesConfig routes) {
        routes.post("/api/v1/employees", this::createEmployee);
        routes.get("/api/v1/employees/{id}", this::getEmployee);
        routes.get("/api/v1/employees/{id}/assignments", this::getAssignments);
        routes.post("/api/v1/schedules", this::createSchedule);
        routes.get("/api/v1/schedules/{id}", this::getSchedule);
        routes.post("/api/v1/assignments", this::createAssignment);
    }

    public void createEmployee(Context ctx) {
        EmployeeDto request = ctx.bodyAsClass(EmployeeDto.class);
        if (request == null) throw new IllegalArgumentException("Employee body is required");
        Employee saved = registerEmployee.execute(request.id(), request.name());
        ctx.status(201);
        ctx.json(new EmployeeDto(saved.id(), saved.name()));
    }

    public void getEmployee(Context ctx) {
        Employee employee = query.employeeById(ctx.pathParam("id"))
                .orElseThrow(() -> new NotFoundResponse("Employee not found"));
        ctx.json(new EmployeeDto(employee.id(), employee.name()));
    }

    public void createSchedule(Context ctx) {
        var saved = registerSchedule.execute(ScheduleMapper.fromDto(ctx.bodyAsClass(ScheduleDto.class)));
        ctx.status(201);
        ctx.json(ScheduleMapper.toDto(saved));
    }

    public void getSchedule(Context ctx) {
        var schedule = query.scheduleById(ctx.pathParam("id"))
                .orElseThrow(() -> new NotFoundResponse("Schedule not found"));
        ctx.json(ScheduleMapper.toDto(schedule));
    }

    public void createAssignment(Context ctx) {
        AssignmentDto request = ctx.bodyAsClass(AssignmentDto.class);
        if (request == null) throw new IllegalArgumentException("Assignment body is required");
        ScheduleAssignment saved = assignSchedule.execute(
                request.employeeId(), request.scheduleId(), dateOf(request.validFrom()), dateOf(request.validThrough()));
        ctx.status(201);
        ctx.json(toDto(saved));
    }

    public void getAssignments(Context ctx) {
        String employeeId = ctx.pathParam("id");
        if (query.employeeById(employeeId).isEmpty()) throw new NotFoundResponse("Employee not found");
        ctx.json(query.assignmentsOf(employeeId).stream().map(AdministrationHandlers::toDto).toList());
    }

    private static AssignmentDto toDto(ScheduleAssignment assignment) {
        return new AssignmentDto(assignment.employeeId(), assignment.scheduleId(),
                assignment.validFrom().toString(), assignment.validThrough().toString());
    }

    private static LocalDate dateOf(String value) {
        try {
            return LocalDate.parse(required(value, "date"));
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Invalid date. Expected YYYY-MM-DD", e);
        }
    }
}
