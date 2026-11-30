package software.ulpgc.register.frontend.port;

import software.ulpgc.register.frontend.model.PunchReceipt;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@FunctionalInterface
public interface PresenceGateway {
    CompletableFuture<Optional<PunchReceipt>> lastPunch(String employeeId);
}
