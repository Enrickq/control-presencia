package software.ulpgc.register.domain.rule;

import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.attendance.AttendanceStatus;
import software.ulpgc.register.domain.model.schedule.TimeSlot;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public record WorkDay(List<WorkPeriod> periods, boolean incomplete) {

    public WorkDay {
        periods = List.copyOf(periods);
    }

    public static WorkDay of(LocalDate date, List<StoredTrackingEvent> events) {
        PunchPairing pairing = new PunchPairing(date);
        events.stream()
                .sorted(Comparator.comparing(StoredTrackingEvent::ts))
                .forEach(pairing::accept);
        return pairing.workDay();
    }

    public long workedMinutes() {
        return periods.stream().mapToLong(WorkPeriod::minutes).sum();
    }

    public long lateMinutes(LocalDate date, List<TimeSlot> slots) {
        return slots.stream().mapToLong(slot -> lateMinutes(date, slot)).sum();
    }

    public long earlyMinutes(LocalDate date, List<TimeSlot> slots) {
        if (incomplete) return 0;
        return slots.stream().mapToLong(slot -> earlyMinutes(date, slot)).sum();
    }

    public AttendanceStatus statusFor(long expectedMinutes) {
        if (incomplete) return AttendanceStatus.INCOMPLETE;
        if (expectedMinutes == 0) return periods.isEmpty() ? AttendanceStatus.OFF : AttendanceStatus.UNSCHEDULED;
        return periods.isEmpty() ? AttendanceStatus.ABSENT : AttendanceStatus.PRESENT;
    }

    private long lateMinutes(LocalDate date, TimeSlot slot) {
        Instant scheduledStart = slot.startOn(date);
        return periods.stream()
                .filter(period -> period.overlaps(scheduledStart, slot.endOn(date)))
                .map(period -> later(period.start(), scheduledStart))
                .min(Comparator.naturalOrder())
                .map(arrival -> Duration.between(scheduledStart, arrival).toMinutes())
                .orElse(0L);
    }

    private long earlyMinutes(LocalDate date, TimeSlot slot) {
        Instant scheduledEnd = slot.endOn(date);
        return periods.stream()
                .filter(period -> period.overlaps(slot.startOn(date), scheduledEnd))
                .map(WorkPeriod::end)
                .max(Comparator.naturalOrder())
                .filter(departure -> departure.isBefore(scheduledEnd))
                .map(departure -> Duration.between(departure, scheduledEnd).toMinutes())
                .orElse(0L);
    }

    private static Instant later(Instant a, Instant b) {
        return a.isAfter(b) ? a : b;
    }
}
