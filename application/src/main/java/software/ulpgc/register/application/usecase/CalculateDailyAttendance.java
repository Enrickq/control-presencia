package software.ulpgc.register.application.usecase;

import software.ulpgc.register.application.port.in.DailyAttendanceQuery;
import software.ulpgc.register.application.port.out.EventStore;
import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.attendance.AttendanceSummary;
import software.ulpgc.register.domain.model.schedule.Schedule;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;
import software.ulpgc.register.domain.rule.WorkDay;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public record CalculateDailyAttendance(EventStore eventStore) implements DailyAttendanceQuery {

    public CalculateDailyAttendance {
        Objects.requireNonNull(eventStore);
    }

    @Override
    public AttendanceSummary execute(String employeeId, LocalDate date, Schedule schedule, ScheduleAssignment assignment) {
        Objects.requireNonNull(date);
        Objects.requireNonNull(schedule);
        Objects.requireNonNull(assignment);
        validateAssignment(employeeId, date, schedule, assignment);
        WorkDay workDay = WorkDay.of(date, eventsOf(employeeId, date));
        long expectedMinutes = schedule.expectedMinutesOn(date);
        return new AttendanceSummary(
                employeeId,
                date,
                expectedMinutes,
                workDay.workedMinutes(),
                workDay.lateMinutes(date, schedule.slotsOn(date)),
                workDay.earlyMinutes(date, schedule.slotsOn(date)),
                workDay.statusFor(expectedMinutes)
        );
    }

    private void validateAssignment(String employeeId, LocalDate date, Schedule schedule, ScheduleAssignment assignment) {
        if (employeeId == null || employeeId.isBlank()) {
            throw new IllegalArgumentException("Employee id is required");
        }
        if (!assignment.employeeId().equals(employeeId)
                || !assignment.scheduleId().equals(schedule.id())
                || !assignment.isActiveOn(date)) {
            throw new IllegalArgumentException("No matching active schedule assignment");
        }
    }

    private List<StoredTrackingEvent> eventsOf(String employeeId, LocalDate date) {
        return Stream.concat(eventStore.read(date).stream(), eventStore.read(date.plusDays(1)).stream())
                .filter(event -> event.employeeId().equals(employeeId))
                .toList();
    }
}
