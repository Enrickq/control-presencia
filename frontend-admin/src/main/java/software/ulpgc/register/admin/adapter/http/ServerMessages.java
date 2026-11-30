package software.ulpgc.register.admin.adapter.http;

import java.util.Map;

final class ServerMessages {
    private static final Map<String, String> SPANISH = Map.ofEntries(
            Map.entry("Employee already exists", "Ya existe un empleado con ese código."),
            Map.entry("Schedule already exists", "Ya existe un horario con ese código."),
            Map.entry("Employee does not exist", "No existe el empleado indicado."),
            Map.entry("Schedule does not exist", "No existe el horario indicado."),
            Map.entry("Assignment does not exist", "No existe una asignación que empiece en esa fecha."),
            Map.entry("New end must fall within the current assignment", "La nueva fecha final debe estar dentro de la asignación actual."),
            Map.entry("Employee name is required", "Escribe el nuevo nombre del empleado."),
            Map.entry("Holiday already exists", "Ya hay un festivo registrado en esa fecha."),
            Map.entry("Schedule assignments overlap", "El empleado ya tiene una asignación en ese período."),
            Map.entry("Split schedule slots must not overlap or touch", "Deja una pausa entre los tramos del horario partido."),
            Map.entry("Split schedule slots must be within one day", "Los tramos del horario partido deben terminar el mismo día.")
    );

    private ServerMessages() {}

    static String translate(String reason) {
        if (reason.isBlank()) return "El servidor no ha confirmado la operación.";
        return SPANISH.getOrDefault(reason, reason);
    }
}
