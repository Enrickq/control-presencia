package software.ulpgc.register.application.usecase.audit;

import software.ulpgc.register.application.port.in.AdministrationQuery;
import software.ulpgc.register.application.port.in.EndAssignmentCommand;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.LocalDate;

import static software.ulpgc.register.domain.model.audit.ChangeSubject.ASSIGNMENT;

public record AuditedEndAssignment(EndAssignmentCommand command, AdministrationQuery query, ChangeRecorder recorder)
        implements EndAssignmentCommand {

    @Override
    public ScheduleAssignment execute(String employeeId, LocalDate validFrom, LocalDate newEnd) {
        String previous = query.assignmentsOf(employeeId).stream()
                .filter(assignment -> assignment.validFrom().equals(validFrom))
                .map(assignment -> assignment.validThrough().toString()).findFirst().orElse("");
        ScheduleAssignment ended = command.execute(employeeId, validFrom, newEnd);
        recorder.updated(ASSIGNMENT, employeeId, "schedule=" + ended.scheduleId() + " from " + validFrom
                + ", validThrough: " + previous + " -> " + ended.validThrough());
        return ended;
    }
}
