package software.ulpgc.register.rule;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.Place;
import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.TrackingEvent;
import software.ulpgc.register.domain.model.TrackingType;
import software.ulpgc.register.domain.rule.PunchSequence;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PunchSequenceTest {

    private static final Instant NINE = Instant.parse("2026-11-20T09:00:00Z");

    @Test
    void acceptsFirstEntryOfAnEmployee() {
        assertThatCode(() -> new PunchSequence(List.of()).validate(punch(NINE, TrackingType.In)))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsSecondEntryWhileOneIsOpen() {
        PunchSequence sequence = new PunchSequence(List.of(stored(NINE, TrackingType.In)));

        assertThatThrownBy(() -> sequence.validate(punch(NINE.plusSeconds(60), TrackingType.In)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Employee is already checked in");
    }

    @Test
    void rejectsExitWithoutPreviousEntry() {
        assertThatThrownBy(() -> new PunchSequence(List.of()).validate(punch(NINE, TrackingType.Out)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot check out without a previous entry");
    }

    @Test
    void rejectsPunchesOutOfChronologicalOrder() {
        PunchSequence sequence = new PunchSequence(List.of(stored(NINE, TrackingType.In)));

        assertThatThrownBy(() -> sequence.validate(punch(NINE.minusSeconds(60), TrackingType.Out)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ignoresHistoryOfOtherEmployees() {
        PunchSequence sequence = new PunchSequence(List.of(
                new StoredTrackingEvent(NINE, "OTHER", "SITE", TrackingType.In)));

        assertThatCode(() -> sequence.validate(punch(NINE.plusSeconds(60), TrackingType.In)))
                .doesNotThrowAnyException();
    }

    private static TrackingEvent punch(Instant ts, TrackingType type) {
        return new TrackingEvent(ts, new Employee("EMP", "Demo"), new Place("SITE", "Site"), type);
    }

    private static StoredTrackingEvent stored(Instant ts, TrackingType type) {
        return new StoredTrackingEvent(ts, "EMP", "SITE", type);
    }
}
