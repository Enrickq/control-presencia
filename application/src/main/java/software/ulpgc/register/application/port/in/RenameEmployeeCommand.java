package software.ulpgc.register.application.port.in;

import software.ulpgc.register.domain.model.Employee;

public interface RenameEmployeeCommand {
    Employee execute(String employeeId, String newName);
}
