package software.ulpgc.register.infrastructure.adapter.out.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.audit.ChangeRecord;
import software.ulpgc.register.domain.model.audit.ChangeSubject;
import software.ulpgc.register.domain.model.audit.ChangeType;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class FileModificationsTest {

    @TempDir
    Path directory;

    @Test
    void theLatestEmployeeVersionWinsAndThePreviousOneStaysInTheFile() throws Exception {
        Path path = directory.resolve("employees.jsonl");
        new FileEmployeeRepository(path).save(new Employee("EMP-1", "Ana"));
        new FileEmployeeRepository(path).save(new Employee("EMP-1", "Ana María"));

        assertThat(new FileEmployeeRepository(path).findById("EMP-1")).contains(new Employee("EMP-1", "Ana María"));
        assertThat(Files.readAllLines(path)).hasSize(2);
    }

    @Test
    void aShortenedAssignmentReplacesItsPreviousVersion() {
        Path path = directory.resolve("assignments.jsonl");
        LocalDate from = LocalDate.of(2026, 12, 1);
        var original = new ScheduleAssignment("EMP-1", "OFFICE", from, LocalDate.of(2026, 12, 31));
        var shortened = original.endingOn(LocalDate.of(2026, 12, 15));
        new FileScheduleAssignmentRepository(path).save(original);
        new FileScheduleAssignmentRepository(path).save(shortened);

        assertThat(new FileScheduleAssignmentRepository(path).findByEmployeeId("EMP-1")).containsExactly(shortened);
    }

    @Test
    void theChangeLogSurvivesARestart() {
        Path path = directory.resolve("changes.jsonl");
        var change = new ChangeRecord(Instant.parse("2026-12-01T09:00:00Z"), ChangeSubject.EMPLOYEE, "EMP-1",
                ChangeType.UPDATED, "name: Ana -> Ana María");
        new FileChangeLog(path).record(change);

        assertThat(new FileChangeLog(path).all()).containsExactly(change);
    }
}
