package software.ulpgc.register.application.usecase;

import software.ulpgc.register.application.port.in.RenameEmployeeCommand;
import software.ulpgc.register.application.port.out.EmployeeRepository;
import software.ulpgc.register.domain.model.Employee;

import java.util.Objects;

public record RenameEmployee(EmployeeRepository employees) implements RenameEmployeeCommand {

    public RenameEmployee {
        Objects.requireNonNull(employees);
    }

    @Override
    public Employee execute(String employeeId, String newName) {
        Employee renamed = employees.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee does not exist"))
                .renamedTo(newName);
        employees.save(renamed);
        return renamed;
    }
}
