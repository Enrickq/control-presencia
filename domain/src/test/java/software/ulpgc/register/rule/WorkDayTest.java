package software.ulpgc.register.rule;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.TrackingType;
import software.ulpgc.register.domain.model.attendance.AttendanceStatus;
import software.ulpgc.register.domain.model.schedule.TimeSlot;
import software.ulpgc.register.domain.rule.WorkDay;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkDayTest {

    private static final LocalDate DAY = LocalDate.parse("2026-11-20");
    private static final TimeSlot OFFICE = new TimeSlot(LocalTime.of(8, 0), LocalTime.of(16, 0));

    @Test
    void pairsEntryAndExitIntoWorkedMinutesAndLateness() {
        WorkDay day = WorkDay.of(DAY, List.of(
                event("2026-11-20T16:05:00Z", TrackingType.Out),
                event("2026-11-20T08:10:00Z", TrackingType.In)));

        assertThat(day.workedMinutes()).isEqualTo(475);
        assertThat(day.lateMinutes(DAY, List.of(OFFICE))).isEqualTo(10);
        assertThat(day.statusFor(480)).isEqualTo(AttendanceStatus.PRESENT);
    }

    @Test
    void measuresAnEarlyDepartureAgainstTheEndOfEachSlot() {
        TimeSlot morning = new TimeSlot(LocalTime.of(9, 0), LocalTime.of(13, 0));
        TimeSlot evening = new TimeSlot(LocalTime.of(17, 0), LocalTime.of(21, 0));
        WorkDay day = WorkDay.of(DAY, List.of(
                event("2026-11-20T09:00:00Z", TrackingType.In), event("2026-11-20T12:40:00Z", TrackingType.Out),
                event("2026-11-20T17:00:00Z", TrackingType.In), event("2026-11-20T21:00:00Z", TrackingType.Out)));

        assertThat(day.earlyMinutes(DAY, List.of(morning, evening))).isEqualTo(20);
    }

    @Test
    void anOpenEntryIsNotCountedAsAnEarlyDeparture() {
        WorkDay day = WorkDay.of(DAY, List.of(event("2026-11-20T08:00:00Z", TrackingType.In)));

        assertThat(day.earlyMinutes(DAY, List.of(OFFICE))).isZero();
    }

    @Test
    void marksOpenEntryAsIncomplete() {
        WorkDay day = WorkDay.of(DAY, List.of(event("2026-11-20T08:00:00Z", TrackingType.In)));

        assertThat(day.statusFor(480)).isEqualTo(AttendanceStatus.INCOMPLETE);
    }

    @Test
    void attributesOvernightWorkToTheEntryDay() {
        WorkDay day = WorkDay.of(DAY, List.of(
                event("2026-11-20T22:00:00Z", TrackingType.In),
                event("2026-11-21T06:00:00Z", TrackingType.Out)));

        assertThat(day.workedMinutes()).isEqualTo(480);
        assertThat(day.incomplete()).isFalse();
    }

    @Test
    void distinguishesAbsenceDayOffAndUnscheduledWork() {
        WorkDay empty = WorkDay.of(DAY, List.of());
        WorkDay worked = WorkDay.of(DAY, List.of(
                event("2026-11-20T10:00:00Z", TrackingType.In),
                event("2026-11-20T11:00:00Z", TrackingType.Out)));

        assertThat(empty.statusFor(480)).isEqualTo(AttendanceStatus.ABSENT);
        assertThat(empty.statusFor(0)).isEqualTo(AttendanceStatus.OFF);
        assertThat(worked.statusFor(0)).isEqualTo(AttendanceStatus.UNSCHEDULED);
    }

    private static StoredTrackingEvent event(String ts, TrackingType type) {
        return new StoredTrackingEvent(Instant.parse(ts), "EMP", "SITE", type);
    }
}
