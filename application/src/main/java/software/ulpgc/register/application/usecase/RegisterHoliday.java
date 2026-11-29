package software.ulpgc.register.application.usecase;

import software.ulpgc.register.application.port.in.RegisterHolidayCommand;
import software.ulpgc.register.application.port.out.HolidayRepository;
import software.ulpgc.register.domain.model.calendar.Holiday;

import java.util.Objects;

public record RegisterHoliday(HolidayRepository holidays) implements RegisterHolidayCommand {

    public RegisterHoliday {
        Objects.requireNonNull(holidays);
    }

    @Override
    public Holiday execute(Holiday holiday) {
        if (holidays.findAll().stream().anyMatch(existing -> existing.date().equals(holiday.date()))) {
            throw new IllegalStateException("Holiday already exists");
        }
        holidays.save(holiday);
        return holiday;
    }
}
