package software.ulpgc.register.application.usecase;

import software.ulpgc.register.application.port.in.EndAssignmentCommand;
import software.ulpgc.register.application.port.out.ScheduleAssignmentRepository;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.LocalDate;
import java.util.Objects;

public record EndAssignment(ScheduleAssignmentRepository assignments) implements EndAssignmentCommand {

    public EndAssignment {
        Objects.requireNonNull(assignments);
    }

    @Override
    public ScheduleAssignment execute(String employeeId, LocalDate validFrom, LocalDate newEnd) {
        ScheduleAssignment ended = assignments.findByEmployeeId(employeeId).stream()
                .filter(assignment -> assignment.validFrom().equals(validFrom))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Assignment does not exist"))
                .endingOn(newEnd);
        assignments.save(ended);
        return ended;
    }
}
