package software.ulpgc.register.infrastructure.configuration;

import io.javalin.Javalin;
import software.ulpgc.register.application.port.out.Repositories;
import software.ulpgc.register.application.usecase.AssignScheduleToEmployee;
import software.ulpgc.register.application.usecase.CalculateDailyAttendance;
import software.ulpgc.register.application.usecase.EndAssignment;
import software.ulpgc.register.application.usecase.GetDailyAttendance;
import software.ulpgc.register.application.usecase.ListChanges;
import software.ulpgc.register.application.usecase.ListHolidays;
import software.ulpgc.register.application.usecase.ListTrackingEvents;
import software.ulpgc.register.application.usecase.ReadAdministrationData;
import software.ulpgc.register.application.usecase.RegisterEmployee;
import software.ulpgc.register.application.usecase.RegisterHoliday;
import software.ulpgc.register.application.usecase.RegisterSchedule;
import software.ulpgc.register.application.usecase.RegisterTrackingEvent;
import software.ulpgc.register.application.usecase.RenameEmployee;
import software.ulpgc.register.application.usecase.ResolveDailySchedule;
import software.ulpgc.register.application.usecase.audit.AuditedAssignSchedule;
import software.ulpgc.register.application.usecase.audit.AuditedEndAssignment;
import software.ulpgc.register.application.usecase.audit.AuditedRegisterEmployee;
import software.ulpgc.register.application.usecase.audit.AuditedRegisterHoliday;
import software.ulpgc.register.application.usecase.audit.AuditedRegisterSchedule;
import software.ulpgc.register.application.usecase.audit.AuditedRenameEmployee;
import software.ulpgc.register.application.usecase.audit.ChangeRecorder;
import software.ulpgc.register.infrastructure.adapter.in.http.AdministrationHandlers;
import software.ulpgc.register.infrastructure.adapter.in.http.ApiServer;
import software.ulpgc.register.infrastructure.adapter.in.http.AttendanceHandlers;
import software.ulpgc.register.infrastructure.adapter.in.http.HolidayHandlers;
import software.ulpgc.register.infrastructure.adapter.in.http.ModificationHandlers;
import software.ulpgc.register.infrastructure.adapter.in.http.PunchHandlers;

import java.nio.file.Path;
import java.time.Clock;
import java.util.List;

public final class ServerMain {

    private ServerMain() {
    }

    public static void main(String[] args) {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "7070"));
        Path dataDirectory = Path.of(System.getenv().getOrDefault("DATA_DIR", "data/events"));
        createServer(dataDirectory).start("0.0.0.0", port);
    }

    public static Javalin createServer(Path dataDirectory) {
        return createServer(FileRepositories.in(dataDirectory));
    }

    public static Javalin createServer(Repositories data) {
        ChangeRecorder recorder = new ChangeRecorder(data.changes(), Clock.systemUTC());
        return ApiServer.create(List.of(
                punches(data),
                administration(data, recorder),
                modifications(data, recorder),
                holidays(data, recorder),
                attendance(data)));
    }

    private static PunchHandlers punches(Repositories data) {
        return new PunchHandlers(
                new RegisterTrackingEvent(data.events(), data.employees()),
                new ListTrackingEvents(data.events()));
    }

    private static AdministrationHandlers administration(Repositories data, ChangeRecorder recorder) {
        return new AdministrationHandlers(
                new AuditedRegisterEmployee(new RegisterEmployee(data.employees()), recorder),
                new AuditedRegisterSchedule(new RegisterSchedule(data.schedules()), recorder),
                new AuditedAssignSchedule(
                        new AssignScheduleToEmployee(data.employees(), data.schedules(), data.assignments()), recorder),
                query(data));
    }

    private static ModificationHandlers modifications(Repositories data, ChangeRecorder recorder) {
        return new ModificationHandlers(
                new AuditedRenameEmployee(new RenameEmployee(data.employees()), query(data), recorder),
                new AuditedEndAssignment(new EndAssignment(data.assignments()), query(data), recorder),
                new ListChanges(data.changes()));
    }

    private static HolidayHandlers holidays(Repositories data, ChangeRecorder recorder) {
        return new HolidayHandlers(
                new AuditedRegisterHoliday(new RegisterHoliday(data.holidays()), recorder),
                new ListHolidays(data.holidays()));
    }

    private static AttendanceHandlers attendance(Repositories data) {
        return new AttendanceHandlers(new GetDailyAttendance(
                data.employees(),
                new ResolveDailySchedule(data.assignments(), data.schedules(), data.holidays()),
                new CalculateDailyAttendance(data.events())));
    }

    private static ReadAdministrationData query(Repositories data) {
        return new ReadAdministrationData(data.employees(), data.schedules(), data.assignments());
    }
}
