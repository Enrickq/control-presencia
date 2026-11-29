package software.ulpgc.register.application.usecase;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.application.port.out.ChangeLog;
import software.ulpgc.register.application.port.out.EmployeeRepository;
import software.ulpgc.register.application.port.out.ScheduleAssignmentRepository;
import software.ulpgc.register.application.port.out.ScheduleRepository;
import software.ulpgc.register.application.usecase.audit.AuditedEndAssignment;
import software.ulpgc.register.application.usecase.audit.AuditedRegisterEmployee;
import software.ulpgc.register.application.usecase.audit.AuditedRenameEmployee;
import software.ulpgc.register.application.usecase.audit.ChangeRecorder;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.audit.ChangeRecord;
import software.ulpgc.register.domain.model.audit.ChangeSubject;
import software.ulpgc.register.domain.model.audit.ChangeType;
import software.ulpgc.register.domain.model.schedule.Schedule;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModificationUseCasesTest {

    private static final Instant NOW = Instant.parse("2026-12-01T09:00:00Z");
    private static final LocalDate DECEMBER_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DECEMBER_15 = LocalDate.of(2026, 12, 15);
    private static final LocalDate DECEMBER_31 = LocalDate.of(2026, 12, 31);

    private final Employees employees = new Employees();
    private final Assignments assignments = new Assignments();
    private final Changes changes = new Changes();
    private final ChangeRecorder recorder = new ChangeRecorder(changes, Clock.fixed(NOW, ZoneOffset.UTC));
    private final ReadAdministrationData query = new ReadAdministrationData(employees, new NoSchedules(), assignments);

    @Test
    void renamingAnEmployeeKeepsTheOldNameInTheChangeHistory() {
        new AuditedRegisterEmployee(new RegisterEmployee(employees), recorder).execute("EMP-1", "Ana");

        Employee renamed = new AuditedRenameEmployee(new RenameEmployee(employees), query, recorder)
                .execute("EMP-1", "Ana María");

        assertThat(renamed.name()).isEqualTo("Ana María");
        assertThat(employees.findById("EMP-1")).contains(renamed);
        assertThat(new ListChanges(changes).changesOf("EMP-1")).containsExactly(
                new ChangeRecord(NOW, ChangeSubject.EMPLOYEE, "EMP-1", ChangeType.CREATED, "name=Ana"),
                new ChangeRecord(NOW, ChangeSubject.EMPLOYEE, "EMP-1", ChangeType.UPDATED, "name: Ana -> Ana María"));
    }

    @Test
    void renamingAnUnknownEmployeeFailsWithoutRecordingAChange() {
        var rename = new AuditedRenameEmployee(new RenameEmployee(employees), query, recorder);

        assertThatThrownBy(() -> rename.execute("EMP-404", "Nadie"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Employee does not exist");
        assertThat(changes.all()).isEmpty();
    }

    @Test
    void endingAnAssignmentShortensItAndRecordsBothDates() {
        assignments.save(new ScheduleAssignment("EMP-1", "OFFICE", DECEMBER_1, DECEMBER_31));

        ScheduleAssignment ended = new AuditedEndAssignment(new EndAssignment(assignments), query, recorder)
                .execute("EMP-1", DECEMBER_1, DECEMBER_15);

        assertThat(ended.validThrough()).isEqualTo(DECEMBER_15);
        assertThat(assignments.findByEmployeeId("EMP-1")).containsExactly(ended);
        assertThat(changes.all()).singleElement()
                .extracting(ChangeRecord::detail)
                .isEqualTo("schedule=OFFICE from 2026-12-01, validThrough: 2026-12-31 -> 2026-12-15");
    }

    @Test
    void endingAnAssignmentThatDoesNotExistIsRejected() {
        assertThatThrownBy(() -> new EndAssignment(assignments).execute("EMP-1", DECEMBER_1, DECEMBER_15))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Assignment does not exist");
    }

    private static final class Employees implements EmployeeRepository {
        private final Map<String, Employee> values = new LinkedHashMap<>();
        @Override public void save(Employee employee) { values.put(employee.id(), employee); }
        @Override public Optional<Employee> findById(String employeeId) { return Optional.ofNullable(values.get(employeeId)); }
    }

    private static final class Assignments implements ScheduleAssignmentRepository {
        private final Map<String, ScheduleAssignment> values = new LinkedHashMap<>();
        @Override public void save(ScheduleAssignment assignment) {
            values.put(assignment.employeeId() + "@" + assignment.validFrom(), assignment);
        }
        @Override public List<ScheduleAssignment> findByEmployeeId(String employeeId) {
            return values.values().stream().filter(value -> value.employeeId().equals(employeeId)).toList();
        }
    }

    private static final class NoSchedules implements ScheduleRepository {
        @Override public void save(Schedule schedule) { }
        @Override public Optional<Schedule> findById(String scheduleId) { return Optional.empty(); }
    }

    private static final class Changes implements ChangeLog {
        private final List<ChangeRecord> values = new ArrayList<>();
        @Override public void record(ChangeRecord change) { values.add(change); }
        @Override public List<ChangeRecord> all() { return List.copyOf(values); }
    }
}
