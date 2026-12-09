package software.ulpgc.register.application.port.out;

public interface Repositories {

    EventStore events();

    EmployeeRepository employees();

    ScheduleRepository schedules();

    ScheduleAssignmentRepository assignments();

    HolidayRepository holidays();

    ChangeLog changes();
}
