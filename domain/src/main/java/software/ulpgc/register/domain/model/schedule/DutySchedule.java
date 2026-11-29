package software.ulpgc.register.domain.model.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record DutySchedule(
        String id,
        String name,
        Map<DayOfWeek, TimeSlot> weeklySlots,
        DutyMode mode
) implements Schedule {

    public DutySchedule {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Schedule id is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Schedule name is required");
        }
        Objects.requireNonNull(weeklySlots);
        Objects.requireNonNull(mode, "Duty mode is required");
        if (weeklySlots.isEmpty()) {
            throw new IllegalArgumentException("At least one duty is required");
        }
        weeklySlots = Map.copyOf(weeklySlots);
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        return mode == DutyMode.ON_SITE ? availabilityOn(date) : List.of();
    }

    public List<TimeSlot> availabilityOn(LocalDate date) {
        return Optional.ofNullable(weeklySlots.get(date.getDayOfWeek()))
                .map(List::of)
                .orElse(List.of());
    }
}
