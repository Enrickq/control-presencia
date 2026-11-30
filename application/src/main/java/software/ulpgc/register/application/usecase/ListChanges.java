package software.ulpgc.register.application.usecase;

import software.ulpgc.register.application.port.in.ChangeHistoryQuery;
import software.ulpgc.register.application.port.out.ChangeLog;
import software.ulpgc.register.domain.model.audit.ChangeRecord;

import java.util.List;

public record ListChanges(ChangeLog changes) implements ChangeHistoryQuery {
    @Override
    public List<ChangeRecord> changesOf(String subjectId) {
        return changes.all().stream().filter(change -> change.subjectId().equals(subjectId)).toList();
    }

    @Override
    public List<ChangeRecord> allChanges() {
        return changes.all();
    }
}
