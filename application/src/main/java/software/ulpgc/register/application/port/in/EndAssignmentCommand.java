package software.ulpgc.register.application.port.in;

import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.LocalDate;

public interface EndAssignmentCommand {
    ScheduleAssignment execute(String employeeId, LocalDate validFrom, LocalDate newEnd);
}
