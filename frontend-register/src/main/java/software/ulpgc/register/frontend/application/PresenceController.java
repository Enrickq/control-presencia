package software.ulpgc.register.frontend.application;

import software.ulpgc.register.frontend.model.CurrentPresence;
import software.ulpgc.register.frontend.port.PresenceGateway;
import software.ulpgc.register.frontend.port.PunchException;

import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

public final class PresenceController {
    public interface View {
        void showPresence(CurrentPresence presence);
        void showError(String message);
    }

    private final PresenceGateway gateway;
    private final View view;
    private final Executor ui;

    public PresenceController(PresenceGateway gateway, View view, Executor ui) {
        this.gateway = Objects.requireNonNull(gateway);
        this.view = Objects.requireNonNull(view);
        this.ui = Objects.requireNonNull(ui);
    }

    public void check(String employeeId) {
        if (employeeId == null || employeeId.isBlank()) {
            view.showError("Escribe el identificador del empleado para ver su estado.");
            return;
        }
        String id = employeeId.strip();
        gateway.lastPunch(id).whenComplete((last, error) -> ui.execute(() -> {
            if (error == null) view.showPresence(new CurrentPresence(id, last));
            else view.showError(message(error));
        }));
    }

    private static String message(Throwable error) {
        while (error instanceof CompletionException && error.getCause() != null) error = error.getCause();
        return error instanceof PunchException failure ? failure.getMessage()
                : "No se pudo consultar el estado actual. Comprueba la conexión.";
    }
}
