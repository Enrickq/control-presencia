package software.ulpgc.register.application.usecase.audit;

import software.ulpgc.register.application.port.out.ChangeLog;
import software.ulpgc.register.domain.model.audit.ChangeRecord;
import software.ulpgc.register.domain.model.audit.ChangeSubject;
import software.ulpgc.register.domain.model.audit.ChangeType;

import java.time.Clock;
import java.util.Objects;

public record ChangeRecorder(ChangeLog changes, Clock clock) {

    public ChangeRecorder {
        Objects.requireNonNull(changes);
        Objects.requireNonNull(clock);
    }

    void created(ChangeSubject subject, String subjectId, String detail) {
        changes.record(new ChangeRecord(clock.instant(), subject, subjectId, ChangeType.CREATED, detail));
    }

    void updated(ChangeSubject subject, String subjectId, String detail) {
        changes.record(new ChangeRecord(clock.instant(), subject, subjectId, ChangeType.UPDATED, detail));
    }
}
