package software.ulpgc.register.application.port.in;

import software.ulpgc.register.domain.model.calendar.Holiday;

import java.util.List;

public interface HolidayCalendarQuery {
    List<Holiday> execute();
}
