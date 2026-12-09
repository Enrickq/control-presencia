package software.ulpgc.register.infrastructure.configuration;

import software.ulpgc.register.application.port.out.ChangeLog;
import software.ulpgc.register.application.port.out.EmployeeRepository;
import software.ulpgc.register.application.port.out.EventStore;
import software.ulpgc.register.application.port.out.HolidayRepository;
import software.ulpgc.register.application.port.out.Repositories;
import software.ulpgc.register.application.port.out.ScheduleAssignmentRepository;
import software.ulpgc.register.application.port.out.ScheduleRepository;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.TrackingEvent;
import software.ulpgc.register.domain.model.audit.ChangeRecord;
import software.ulpgc.register.domain.model.calendar.Holiday;
import software.ulpgc.register.domain.model.schedule.Schedule;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

final class InMemoryRepositories implements Repositories {
    private final List<StoredTrackingEvent> events = new ArrayList<>();
    private final Map<String, Employee> employees = new HashMap<>();
    private final Map<String, Schedule> schedules = new HashMap<>();
    private final List<ScheduleAssignment> assignments = new ArrayList<>();
    private final List<Holiday> holidays = new ArrayList<>();
    private final List<ChangeRecord> changes = new ArrayList<>();

    @Override
    public EventStore events() {
        return new EventStore() {
            @Override
            public void register(TrackingEvent event) {
                events.add(new StoredTrackingEvent(event.ts(), event.employee().id(), event.place().id(), event.type()));
            }

            @Override
            public List<StoredTrackingEvent> read(LocalDate day) {
                return events.stream()
                        .filter(event -> LocalDate.ofInstant(event.ts(), ZoneOffset.UTC).equals(day))
                        .toList();
            }
        };
    }

    @Override
    public EmployeeRepository employees() {
        return new EmployeeRepository() {
            @Override
            public void save(Employee employee) {
                employees.put(employee.id(), employee);
            }

            @Override
            public Optional<Employee> findById(String employeeId) {
                return Optional.ofNullable(employees.get(employeeId));
            }
        };
    }

    @Override
    public ScheduleRepository schedules() {
        return new ScheduleRepository() {
            @Override
            public void save(Schedule schedule) {
                schedules.put(schedule.id(), schedule);
            }

            @Override
            public Optional<Schedule> findById(String scheduleId) {
                return Optional.ofNullable(schedules.get(scheduleId));
            }
        };
    }

    @Override
    public ScheduleAssignmentRepository assignments() {
        return new ScheduleAssignmentRepository() {
            @Override
            public void save(ScheduleAssignment assignment) {
                assignments.add(assignment);
            }

            @Override
            public List<ScheduleAssignment> findByEmployeeId(String employeeId) {
                return assignments.stream().filter(a -> a.employeeId().equals(employeeId)).toList();
            }
        };
    }

    @Override
    public HolidayRepository holidays() {
        return new HolidayRepository() {
            @Override
            public void save(Holiday holiday) {
                holidays.add(holiday);
            }

            @Override
            public List<Holiday> findAll() {
                return List.copyOf(holidays);
            }
        };
    }

    @Override
    public ChangeLog changes() {
        return new ChangeLog() {
            @Override
            public void record(ChangeRecord change) {
                changes.add(change);
            }

            @Override
            public List<ChangeRecord> all() {
                return List.copyOf(changes);
            }
        };
    }
}
