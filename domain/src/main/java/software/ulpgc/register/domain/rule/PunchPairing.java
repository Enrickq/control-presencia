package software.ulpgc.register.domain.rule;

import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.TrackingType;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

final class PunchPairing {

    private final Instant nextDayStart;
    private final List<WorkPeriod> periods = new ArrayList<>();
    private Instant openEntry;
    private boolean incomplete;

    PunchPairing(LocalDate date) {
        this.nextDayStart = date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    }

    void accept(StoredTrackingEvent event) {
        if (event.type() == TrackingType.In) enter(event.ts());
        else leave(event.ts());
    }

    WorkDay workDay() {
        return new WorkDay(periods, incomplete || openEntry != null);
    }

    private void enter(Instant ts) {
        incomplete |= openEntry != null;
        openEntry = belongsToDay(ts) ? ts : null;
    }

    private void leave(Instant ts) {
        if (openEntry == null) {
            incomplete |= belongsToDay(ts);
            return;
        }
        if (ts.isAfter(openEntry)) periods.add(new WorkPeriod(openEntry, ts));
        else incomplete = true;
        openEntry = null;
    }

    private boolean belongsToDay(Instant ts) {
        return ts.isBefore(nextDayStart);
    }
}
