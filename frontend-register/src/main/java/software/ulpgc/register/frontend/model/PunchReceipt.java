package software.ulpgc.register.frontend.model;

import java.time.Instant;

public record PunchReceipt(String employeeId, String placeId, PunchType type, Instant timestamp) {
}
