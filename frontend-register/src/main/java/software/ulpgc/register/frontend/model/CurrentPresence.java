package software.ulpgc.register.frontend.model;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public record CurrentPresence(String employeeId, Optional<PunchReceipt> lastPunch) {
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    public boolean inside() {
        return lastPunch.map(punch -> punch.type() == PunchType.IN).orElse(false);
    }

    public String describe() {
        return lastPunch.map(punch -> (inside() ? "Dentro del centro " + punch.placeId() : "Fuera del centro")
                        + " desde el " + TIME.format(punch.timestamp()) + ".")
                .map(state -> "Estado actual de " + employeeId + ": " + state)
                .orElse("Estado actual de " + employeeId + ": sin fichajes desde ayer.");
    }
}
