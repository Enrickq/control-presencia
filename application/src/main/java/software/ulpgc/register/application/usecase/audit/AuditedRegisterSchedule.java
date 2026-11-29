package software.ulpgc.register.application.usecase.audit;

import software.ulpgc.register.application.port.in.RegisterScheduleCommand;
import software.ulpgc.register.domain.model.schedule.Schedule;

import static software.ulpgc.register.domain.model.audit.ChangeSubject.SCHEDULE;

public record AuditedRegisterSchedule(RegisterScheduleCommand command, ChangeRecorder recorder)
        implements RegisterScheduleCommand {

    @Override
    public Schedule execute(Schedule schedule) {
        Schedule saved = command.execute(schedule);
        recorder.created(SCHEDULE, saved.id(), "name=" + saved.name());
        return saved;
    }
}
