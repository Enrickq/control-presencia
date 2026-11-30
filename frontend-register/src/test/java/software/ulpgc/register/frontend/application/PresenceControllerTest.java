package software.ulpgc.register.frontend.application;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.frontend.model.CurrentPresence;
import software.ulpgc.register.frontend.model.PunchReceipt;
import software.ulpgc.register.frontend.model.PunchType;
import software.ulpgc.register.frontend.port.PunchException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;

class PresenceControllerTest {
    private final List<String> shown = new ArrayList<>();
    private final PresenceController.View view = new PresenceController.View() {
        public void showPresence(CurrentPresence presence) { shown.add(presence.describe()); }
        public void showError(String message) { shown.add("error: " + message); }
    };

    @Test
    void showsWhetherTheEmployeeIsInsideAfterTheLastPunch() {
        var entry = new PunchReceipt("E1", "SALA", PunchType.IN, Instant.parse("2026-11-30T08:00:00Z"));
        new PresenceController(id -> CompletableFuture.completedFuture(Optional.of(entry)), view, Runnable::run).check(" E1 ");
        assertThat(shown).containsExactly("Estado actual de E1: Dentro del centro SALA desde el 30/11/2026 08:00 UTC.");
    }

    @Test
    void reportsMissingIdentifierAndGatewayFailures() {
        var controller = new PresenceController(id -> CompletableFuture.failedFuture(
                new PunchException(PunchException.Kind.UNAVAILABLE, "Sin conexión")), view, Runnable::run);
        controller.check(" ");
        controller.check("E1");
        assertThat(shown).containsExactly("error: Escribe el identificador del empleado para ver su estado.", "error: Sin conexión");
    }
}
