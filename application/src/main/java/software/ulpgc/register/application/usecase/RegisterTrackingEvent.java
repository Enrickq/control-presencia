package software.ulpgc.register.application.usecase;

import software.ulpgc.register.application.port.in.RegisterPunchCommand;
import software.ulpgc.register.application.port.out.EmployeeRepository;
import software.ulpgc.register.application.port.out.EventStore;
import software.ulpgc.register.domain.model.StoredTrackingEvent;
import software.ulpgc.register.domain.model.TrackingEvent;
import software.ulpgc.register.domain.rule.PunchSequence;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

public record RegisterTrackingEvent(EventStore eventStore, EmployeeRepository employees)
        implements RegisterPunchCommand {

    @Override
    public synchronized void execute(TrackingEvent event) {
        if (employees.findById(event.employee().id()).isEmpty()) {
            throw new IllegalArgumentException("Employee does not exist");
        }
        new PunchSequence(recentEventsBefore(event)).validate(event);
        eventStore.register(event);
    }

    private List<StoredTrackingEvent> recentEventsBefore(TrackingEvent event) {
        LocalDate day = LocalDate.ofInstant(event.ts(), ZoneOffset.UTC);
        return Stream.concat(eventStore.read(day.minusDays(1)).stream(), eventStore.read(day).stream()).toList();
    }
}
