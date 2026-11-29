package software.ulpgc.register.application.usecase.audit;

import software.ulpgc.register.application.port.in.AssignScheduleCommand;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.LocalDate;

import static software.ulpgc.register.domain.model.audit.ChangeSubject.ASSIGNMENT;

public record AuditedAssignSchedule(AssignScheduleCommand command, ChangeRecorder recorder)
        implements AssignScheduleCommand {

    @Override
    public ScheduleAssignment execute(String employeeId, String scheduleId, LocalDate validFrom, LocalDate validThrough) {
        ScheduleAssignment saved = command.execute(employeeId, scheduleId, validFrom, validThrough);
        recorder.created(ASSIGNMENT, employeeId, "schedule=" + scheduleId + " " + validFrom + ".." + validThrough);
        return saved;
    }
}
