package software.ulpgc.register.application.port.in;

import software.ulpgc.register.domain.model.audit.ChangeRecord;

import java.util.List;

public interface ChangeHistoryQuery {
    List<ChangeRecord> changesOf(String subjectId);
    List<ChangeRecord> allChanges();
}
