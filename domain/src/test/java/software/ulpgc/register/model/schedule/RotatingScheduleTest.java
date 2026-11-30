package software.ulpgc.register.model.schedule;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.domain.model.schedule.RotatingSchedule;
import software.ulpgc.register.domain.model.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class RotatingScheduleTest {
    private static final TimeSlot MORNING = new TimeSlot(LocalTime.of(6, 0), LocalTime.of(14, 0));
    private static final TimeSlot NIGHT = new TimeSlot(LocalTime.of(22, 0), LocalTime.of(6, 0));
    private final RotatingSchedule nurses = new RotatingSchedule("ROT", "Enfermería", LocalDate.of(2026, 11, 2),
            List.of(Map.of(DayOfWeek.MONDAY, MORNING), Map.of(DayOfWeek.MONDAY, NIGHT), Map.of()));

    @Test
    void eachWeekOfTheCycleUsesItsOwnShiftAndTheCycleRepeats() {
        assertThat(nurses.slotsOn(LocalDate.of(2026, 11, 2))).containsExactly(MORNING);
        assertThat(nurses.slotsOn(LocalDate.of(2026, 11, 9))).containsExactly(NIGHT);
        assertThat(nurses.slotsOn(LocalDate.of(2026, 11, 16))).isEmpty();
        assertThat(nurses.slotsOn(LocalDate.of(2026, 11, 23))).containsExactly(MORNING);
        assertThat(nurses.expectedMinutesOn(LocalDate.of(2026, 11, 9))).isEqualTo(480);
    }

    @Test
    void datesBeforeTheCycleStartFollowTheSameRotationBackwards() {
        assertThat(nurses.slotsOn(LocalDate.of(2026, 10, 26))).isEmpty();
        assertThat(nurses.slotsOn(LocalDate.of(2026, 10, 19))).containsExactly(NIGHT);
    }

    @Test
    void rejectsACycleThatDoesNotStartOnMondayOrHasASingleWeek() {
        assertThatThrownBy(() -> new RotatingSchedule("R", "R", LocalDate.of(2026, 11, 3), List.of(Map.of(), Map.of())))
                .hasMessage("Cycle must start on a Monday");
        assertThatThrownBy(() -> new RotatingSchedule("R", "R", LocalDate.of(2026, 11, 2), List.of(Map.of(DayOfWeek.MONDAY, MORNING))))
                .hasMessage("A rotation needs at least two weeks");
    }
}
