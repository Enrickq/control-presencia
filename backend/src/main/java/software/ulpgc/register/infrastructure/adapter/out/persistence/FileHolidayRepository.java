package software.ulpgc.register.infrastructure.adapter.out.persistence;

import com.fasterxml.jackson.databind.node.ObjectNode;
import software.ulpgc.register.application.port.out.HolidayRepository;
import software.ulpgc.register.domain.model.calendar.Holiday;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public final class FileHolidayRepository implements HolidayRepository {

    private final JsonlFile file;

    public FileHolidayRepository(Path path) {
        this.file = new JsonlFile(path);
    }

    @Override
    public void save(Holiday holiday) {
        ObjectNode json = file.newObject();
        json.put("date", holiday.date().toString());
        json.put("name", holiday.name());
        file.append(json);
    }

    @Override
    public List<Holiday> findAll() {
        return file.readAll().stream()
                .map(node -> new Holiday(LocalDate.parse(node.path("date").asText()), node.path("name").asText()))
                .toList();
    }
}
