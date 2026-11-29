package software.ulpgc.register.application.port.in;

import software.ulpgc.register.domain.model.calendar.Holiday;

public interface RegisterHolidayCommand {
    Holiday execute(Holiday holiday);
}
