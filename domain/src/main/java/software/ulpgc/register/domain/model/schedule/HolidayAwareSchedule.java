package software.ulpgc.register.domain.model.schedule;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public record HolidayAwareSchedule(Schedule schedule, Set<LocalDate> holidays) implements Schedule {

    public HolidayAwareSchedule {
        Objects.requireNonNull(schedule);
        holidays = Set.copyOf(holidays);
    }

    @Override
    public String id() {
        return schedule.id();
    }

    @Override
    public String name() {
        return schedule.name();
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return holidays.contains(date) ? List.of() : schedule.slotsOn(date);
    }
}
