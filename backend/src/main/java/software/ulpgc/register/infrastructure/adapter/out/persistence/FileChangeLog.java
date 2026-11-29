package software.ulpgc.register.infrastructure.adapter.out.persistence;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import software.ulpgc.register.application.port.out.ChangeLog;
import software.ulpgc.register.domain.model.audit.ChangeRecord;
import software.ulpgc.register.domain.model.audit.ChangeSubject;
import software.ulpgc.register.domain.model.audit.ChangeType;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

public final class FileChangeLog implements ChangeLog {

    private final JsonlFile file;

    public FileChangeLog(Path path) {
        this.file = new JsonlFile(path);
    }

    @Override
    public void record(ChangeRecord change) {
        ObjectNode json = file.newObject();
        json.put("at", change.at().toString());
        json.put("subject", change.subject().name());
        json.put("subjectId", change.subjectId());
        json.put("type", change.type().name());
        json.put("detail", change.detail());
        file.append(json);
    }

    @Override
    public List<ChangeRecord> all() {
        return file.readAll().stream().map(FileChangeLog::changeOf).toList();
    }

    private static ChangeRecord changeOf(JsonNode node) {
        return new ChangeRecord(
                Instant.parse(node.path("at").asText()),
                ChangeSubject.valueOf(node.path("subject").asText()),
                node.path("subjectId").asText(),
                ChangeType.valueOf(node.path("type").asText()),
                node.path("detail").asText());
    }
}
