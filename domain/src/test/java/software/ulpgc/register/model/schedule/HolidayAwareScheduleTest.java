package software.ulpgc.register.model.schedule;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.domain.model.schedule.ContinuousSchedule;
import software.ulpgc.register.domain.model.schedule.HolidayAwareSchedule;
import software.ulpgc.register.domain.model.schedule.Schedule;
import software.ulpgc.register.domain.model.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class HolidayAwareScheduleTest {

    private static final LocalDate HOLIDAY = LocalDate.of(2026, 12, 8);
    private static final Schedule OFFICE = new ContinuousSchedule(
            "OFFICE", "Oficina", new TimeSlot(LocalTime.of(8, 0), LocalTime.of(16, 0)),
            EnumSet.range(DayOfWeek.MONDAY, DayOfWeek.FRIDAY));

    @Test
    void removesExpectedWorkOnHolidays() {
        Schedule schedule = new HolidayAwareSchedule(OFFICE, Set.of(HOLIDAY));

        assertThat(schedule.expectedMinutesOn(HOLIDAY)).isZero();
        assertThat(schedule.slotsOn(HOLIDAY)).isEmpty();
    }

    @Test
    void keepsTheDecoratedScheduleOnOtherDays() {
        Schedule schedule = new HolidayAwareSchedule(OFFICE, Set.of(HOLIDAY));

        assertThat(schedule.expectedMinutesOn(HOLIDAY.plusDays(1))).isEqualTo(480);
        assertThat(schedule.id()).isEqualTo("OFFICE");
    }
}
