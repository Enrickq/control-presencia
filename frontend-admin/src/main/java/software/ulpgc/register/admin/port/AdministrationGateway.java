package software.ulpgc.register.admin.port;

import software.ulpgc.register.admin.model.Forms.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AdministrationGateway {
    CompletableFuture<Void> createEmployee(Employee employee);
    CompletableFuture<Void> createSchedule(Schedule schedule);
    CompletableFuture<Void> assign(Assignment assignment);
    CompletableFuture<Void> createHoliday(Holiday holiday);
    CompletableFuture<Void> rename(Rename rename);
    CompletableFuture<Void> endAssignment(EndAssignment end);
    CompletableFuture<List<Change>> changes();
}
