package software.ulpgc.register.application.usecase.audit;

import software.ulpgc.register.application.port.in.RegisterHolidayCommand;
import software.ulpgc.register.domain.model.calendar.Holiday;

import static software.ulpgc.register.domain.model.audit.ChangeSubject.HOLIDAY;

public record AuditedRegisterHoliday(RegisterHolidayCommand command, ChangeRecorder recorder)
        implements RegisterHolidayCommand {

    @Override
    public Holiday execute(Holiday holiday) {
        Holiday saved = command.execute(holiday);
        recorder.created(HOLIDAY, saved.date().toString(), "name=" + saved.name());
        return saved;
    }
}
