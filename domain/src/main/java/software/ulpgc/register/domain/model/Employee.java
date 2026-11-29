package software.ulpgc.register.domain.model;

public record Employee(String id, String name) {

    public Employee renamedTo(String newName) {
        if (newName == null || newName.isBlank()) throw new IllegalArgumentException("Employee name is required");
        return new Employee(id, newName.strip());
    }
}
