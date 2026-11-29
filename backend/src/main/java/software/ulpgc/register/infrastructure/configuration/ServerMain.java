
package software.ulpgc.register.infrastructure.configuration;

import io.javalin.Javalin;

import software.ulpgc.register.application.usecase.AssignScheduleToEmployee;
import software.ulpgc.register.application.usecase.CalculateDailyAttendance;
import software.ulpgc.register.application.usecase.GetDailyAttendance;
import software.ulpgc.register.application.usecase.ListHolidays;
import software.ulpgc.register.application.usecase.ListTrackingEvents;
import software.ulpgc.register.application.usecase.ReadAdministrationData;
import software.ulpgc.register.application.usecase.RegisterEmployee;
import software.ulpgc.register.application.usecase.RegisterHoliday;
import software.ulpgc.register.application.usecase.RegisterSchedule;
import software.ulpgc.register.application.usecase.RegisterTrackingEvent;
import software.ulpgc.register.application.usecase.ResolveDailySchedule;
import software.ulpgc.register.infrastructure.adapter.in.http.AdministrationHandlers;
import software.ulpgc.register.infrastructure.adapter.in.http.ApiServer;
import software.ulpgc.register.infrastructure.adapter.in.http.AttendanceHandlers;
import software.ulpgc.register.infrastructure.adapter.in.http.HolidayHandlers;
import software.ulpgc.register.infrastructure.adapter.in.http.PunchHandlers;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileEmployeeRepository;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileEventStore;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileHolidayRepository;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileScheduleAssignmentRepository;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileScheduleRepository;


import java.nio.file.Path;

public final class ServerMain {

    private ServerMain() {
    }

    public static void main(String[] args) {
        int port = Integer.parseInt(
                System.getenv().getOrDefault(
                        "PORT", "7070"
                )
        );

        Path dataDirectory = Path.of(
                System.getenv().getOrDefault(
                        "DATA_DIR", "data/events"
                )
        );

        createServer(dataDirectory).start("0.0.0.0", port);
    }

    public static Javalin createServer(Path dataDirectory) {
        FileEventStore events =
                new FileEventStore(dataDirectory.toFile());

        FileEmployeeRepository employees =
                new FileEmployeeRepository(
                        dataDirectory.resolve("employees.jsonl")
                );

        FileScheduleRepository schedules =
                new FileScheduleRepository(
                        dataDirectory.resolve("schedules.jsonl")
                );

        FileScheduleAssignmentRepository assignments =
                new FileScheduleAssignmentRepository(
                        dataDirectory.resolve("assignments.jsonl")
                );

        FileHolidayRepository holidays =
                new FileHolidayRepository(
                        dataDirectory.resolve("holidays.jsonl")
                );

        AdministrationHandlers administration =
                new AdministrationHandlers(
                        new RegisterEmployee(employees),
                        new RegisterSchedule(schedules),
                        new AssignScheduleToEmployee(
                                employees,
                                schedules,
                                assignments
                        ),
                        new ReadAdministrationData(
                                employees,
                                schedules,
                                assignments
                        )
                );

        AttendanceHandlers attendance =
                new AttendanceHandlers(
                        new GetDailyAttendance(
                                employees,
                                new ResolveDailySchedule(
                                        assignments,
                                        schedules,
                                        holidays
                                ),
                                new CalculateDailyAttendance(events)
                        )
                );

        PunchHandlers punches =
                new PunchHandlers(
                        new RegisterTrackingEvent(events, employees),
                        new ListTrackingEvents(events)
                );

        HolidayHandlers calendar =
                new HolidayHandlers(
                        new RegisterHoliday(holidays),
                        new ListHolidays(holidays)
                );

        return ApiServer.create(punches, administration, calendar, attendance);

    }
}
