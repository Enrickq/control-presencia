package software.ulpgc.register.domain.rule;

import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.TrackingEvent;
import software.ulpgc.register.domain.model.TrackingType;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record PunchSequence(List<StoredTrackingEvent> history) {

    public PunchSequence {
        history = List.copyOf(history);
    }

    public void validate(TrackingEvent next) {
        Optional<StoredTrackingEvent> last = lastEventOf(next.employee().id());
        if (last.isPresent() && !next.ts().isAfter(last.get().ts())) {
            throw new IllegalArgumentException("Tracking events must be chronological");
        }
        TrackingType lastType = last.map(StoredTrackingEvent::type).orElse(null);
        if (next.type() == TrackingType.In && lastType == TrackingType.In) {
            throw new IllegalStateException("Employee is already checked in");
        }
        if (next.type() == TrackingType.Out && lastType != TrackingType.In) {
            throw new IllegalStateException("Cannot check out without a previous entry");
        }
    }

    private Optional<StoredTrackingEvent> lastEventOf(String employeeId) {
        return history.stream()
                .filter(event -> event.employeeId().equals(employeeId))
                .max(Comparator.comparing(StoredTrackingEvent::ts));
    }
}
