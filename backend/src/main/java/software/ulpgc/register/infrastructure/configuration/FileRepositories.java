package software.ulpgc.register.infrastructure.configuration;

import software.ulpgc.register.application.port.out.Repositories;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileChangeLog;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileEmployeeRepository;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileEventStore;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileHolidayRepository;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileScheduleAssignmentRepository;
import software.ulpgc.register.infrastructure.adapter.out.persistence.FileScheduleRepository;

import java.nio.file.Path;

record FileRepositories(
        FileEventStore events,
        FileEmployeeRepository employees,
        FileScheduleRepository schedules,
        FileScheduleAssignmentRepository assignments,
        FileHolidayRepository holidays,
        FileChangeLog changes
) implements Repositories {

    static FileRepositories in(Path directory) {
        return new FileRepositories(
                new FileEventStore(directory.toFile()),
                new FileEmployeeRepository(directory.resolve("employees.jsonl")),
                new FileScheduleRepository(directory.resolve("schedules.jsonl")),
                new FileScheduleAssignmentRepository(directory.resolve("assignments.jsonl")),
                new FileHolidayRepository(directory.resolve("holidays.jsonl")),
                new FileChangeLog(directory.resolve("changes.jsonl")));
    }
}
