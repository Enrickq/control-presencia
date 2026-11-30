package software.ulpgc.register.domain.model.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record RotatingSchedule(
        String id,
        String name,
        LocalDate cycleStart,
        List<Map<DayOfWeek, TimeSlot>> weeks
) implements Schedule {

    public RotatingSchedule {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Schedule id is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Schedule name is required");
        Objects.requireNonNull(cycleStart, "Cycle start is required");
        if (cycleStart.getDayOfWeek() != DayOfWeek.MONDAY) throw new IllegalArgumentException("Cycle must start on a Monday");
        if (weeks == null || weeks.size() < 2) throw new IllegalArgumentException("A rotation needs at least two weeks");
        if (weeks.stream().allMatch(Map::isEmpty)) throw new IllegalArgumentException("At least one shift is required");
        weeks = weeks.stream().map(Map::copyOf).toList();
    }

    @Override
    public List<TimeSlot> slotsOn(LocalDate date) {
        TimeSlot slot = weekOf(date).get(date.getDayOfWeek());
        return slot == null ? List.of() : List.of(slot);
    }

    public Map<DayOfWeek, TimeSlot> weekOf(LocalDate date) {
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        long elapsed = ChronoUnit.WEEKS.between(cycleStart, monday);
        return weeks.get((int) Math.floorMod(elapsed, (long) weeks.size()));
    }
}
