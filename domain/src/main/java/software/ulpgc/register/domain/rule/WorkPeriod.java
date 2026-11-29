package software.ulpgc.register.domain.rule;

import java.time.Duration;
import java.time.Instant;

public record WorkPeriod(Instant start, Instant end) {

    public long minutes() {
        return Duration.between(start, end).toMinutes();
    }

    public boolean overlaps(Instant from, Instant to) {
        return end.isAfter(from) && start.isBefore(to);
    }
}
