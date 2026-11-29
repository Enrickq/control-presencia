package software.ulpgc.register.application.usecase.audit;

import software.ulpgc.register.application.port.in.AdministrationQuery;
import software.ulpgc.register.application.port.in.RenameEmployeeCommand;
import software.ulpgc.register.domain.model.Employee;

import static software.ulpgc.register.domain.model.audit.ChangeSubject.EMPLOYEE;

public record AuditedRenameEmployee(RenameEmployeeCommand command, AdministrationQuery query, ChangeRecorder recorder)
        implements RenameEmployeeCommand {

    @Override
    public Employee execute(String employeeId, String newName) {
        String previous = query.employeeById(employeeId).map(Employee::name).orElse("");
        Employee renamed = command.execute(employeeId, newName);
        recorder.updated(EMPLOYEE, employeeId, "name: " + previous + " -> " + renamed.name());
        return renamed;
    }
}
