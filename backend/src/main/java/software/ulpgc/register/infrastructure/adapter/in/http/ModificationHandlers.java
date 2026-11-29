package software.ulpgc.register.infrastructure.adapter.in.http;

import io.javalin.config.RoutesConfig;
import io.javalin.http.Context;
import software.ulpgc.register.application.port.in.ChangeHistoryQuery;
import software.ulpgc.register.application.port.in.EndAssignmentCommand;
import software.ulpgc.register.application.port.in.RenameEmployeeCommand;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.audit.ChangeRecord;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.LocalDate;
import java.util.Objects;

import static software.ulpgc.register.infrastructure.adapter.in.http.RequestFields.required;

public record ModificationHandlers(
        RenameEmployeeCommand renameEmployee,
        EndAssignmentCommand endAssignment,
        ChangeHistoryQuery history
) implements RouteGroup {

    public ModificationHandlers {
        Objects.requireNonNull(renameEmployee);
        Objects.requireNonNull(endAssignment);
        Objects.requireNonNull(history);
    }

    @Override
    public void addTo(RoutesConfig routes) {
        routes.put("/api/v1/employees/{id}", this::rename);
        routes.patch("/api/v1/employees/{id}/assignments/{validFrom}", this::end);
        routes.get("/api/v1/changes", this::changes);
    }

    void rename(Context ctx) {
        RenameDto request = ctx.bodyAsClass(RenameDto.class);
        if (request == null) throw new IllegalArgumentException("Employee body is required");
        Employee renamed = renameEmployee.execute(ctx.pathParam("id"), request.name());
        ctx.json(new EmployeeDto(renamed.id(), renamed.name()));
    }

    void end(Context ctx) {
        EndAssignmentDto request = ctx.bodyAsClass(EndAssignmentDto.class);
        if (request == null) throw new IllegalArgumentException("Assignment body is required");
        ScheduleAssignment ended = endAssignment.execute(ctx.pathParam("id"),
                LocalDate.parse(ctx.pathParam("validFrom")), LocalDate.parse(required(request.validThrough(), "validThrough")));
        ctx.json(new AssignmentDto(ended.employeeId(), ended.scheduleId(),
                ended.validFrom().toString(), ended.validThrough().toString()));
    }

    void changes(Context ctx) {
        String subjectId = ctx.queryParam("subjectId");
        var changes = subjectId == null ? history.allChanges() : history.changesOf(subjectId);
        ctx.json(changes.stream().map(ModificationHandlers::toDto).toList());
    }

    private static ChangeDto toDto(ChangeRecord change) {
        return new ChangeDto(change.at().toString(), change.subject().name(), change.subjectId(),
                change.type().name(), change.detail());
    }
}
