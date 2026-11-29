package software.ulpgc.register.application.usecase;

import software.ulpgc.register.application.port.in.HolidayCalendarQuery;
import software.ulpgc.register.application.port.out.HolidayRepository;
import software.ulpgc.register.domain.model.calendar.Holiday;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public record ListHolidays(HolidayRepository holidays) implements HolidayCalendarQuery {

    public ListHolidays {
        Objects.requireNonNull(holidays);
    }

    @Override
    public List<Holiday> execute() {
        return holidays.findAll().stream()
                .sorted(Comparator.comparing(Holiday::date))
                .toList();
    }
}
