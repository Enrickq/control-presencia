package software.ulpgc.register.application.usecase.audit;

import software.ulpgc.register.application.port.in.RegisterEmployeeCommand;
import software.ulpgc.register.domain.model.Employee;

import static software.ulpgc.register.domain.model.audit.ChangeSubject.EMPLOYEE;

public record AuditedRegisterEmployee(RegisterEmployeeCommand command, ChangeRecorder recorder)
        implements RegisterEmployeeCommand {

    @Override
    public Employee execute(String id, String name) {
        Employee employee = command.execute(id, name);
        recorder.created(EMPLOYEE, employee.id(), "name=" + employee.name());
        return employee;
    }
}
