package software.ulpgc.register.domain.model.audit;

import java.time.Instant;
import java.util.Objects;

public record ChangeRecord(Instant at, ChangeSubject subject, String subjectId, ChangeType type, String detail) {

    public ChangeRecord {
        Objects.requireNonNull(at);
        Objects.requireNonNull(subject);
        Objects.requireNonNull(type);
        if (subjectId == null || subjectId.isBlank()) throw new IllegalArgumentException("Change subject id is required");
        detail = detail == null ? "" : detail;
    }
}
