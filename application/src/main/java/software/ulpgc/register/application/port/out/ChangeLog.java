package software.ulpgc.register.application.port.out;

import software.ulpgc.register.domain.model.audit.ChangeRecord;

import java.util.List;

public interface ChangeLog {
    void record(ChangeRecord change);
    List<ChangeRecord> all();
}
