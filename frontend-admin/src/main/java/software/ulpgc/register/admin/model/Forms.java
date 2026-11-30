package software.ulpgc.register.admin.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Forms {
    private Forms() {}

    private static String required(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Completa el campo " + label + ".");
        return value.strip();
    }

    public record Employee(String id, String name) {
        public Employee {
            id = required(id, "código de empleado");
            name = required(name, "nombre del empleado");
        }
    }

    public record Slot(String start, String end) {
        public static Slot parse(String text) {
            String[] hours = text.strip().split("-", -1);
            if (hours.length != 2) throw new IllegalArgumentException("Escribe cada tramo con el formato 08:00-16:00.");
            try {
                LocalTime from = LocalTime.parse(hours[0].strip());
                LocalTime to = LocalTime.parse(hours[1].strip());
                if (from.equals(to)) throw new IllegalArgumentException("El inicio y el fin del tramo deben ser distintos.");
                return new Slot(from.toString(), to.toString());
            } catch (DateTimeParseException error) {
                throw new IllegalArgumentException("Revisa las horas de los tramos. Ejemplo: 08:00-16:00.", error);
            }
        }
    }

    public record Schedule(String type, String id, String name, Slot slot, List<Slot> slots,
                           Set<DayOfWeek> workingDays, Map<DayOfWeek, Slot> weeklySlots, String mode,
                           String cycleStart, List<Map<DayOfWeek, Slot>> weeks) {
        public Schedule {
            id = required(id, "código de horario");
            name = required(name, "nombre del horario");
        }

        private static Set<DayOfWeek> days(Set<DayOfWeek> days) {
            if (days.isEmpty()) throw new IllegalArgumentException("Selecciona al menos un día de trabajo.");
            return Set.copyOf(days);
        }

        public static Schedule continuous(String id, String name, Slot slot, Set<DayOfWeek> days) {
            return new Schedule("CONTINUOUS", id, name, slot, null, days(days), null, null, null, null);
        }

        public static Schedule split(String id, String name, List<Slot> slots, Set<DayOfWeek> days) {
            if (slots.size() < 2) throw new IllegalArgumentException("Introduce al menos dos tramos separados por comas.");
            return new Schedule("SPLIT", id, name, null, List.copyOf(slots), days(days), null, null, null, null);
        }

        public static Schedule shift(String id, String name, Map<DayOfWeek, Slot> slots) {
            return new Schedule("SHIFT", id, name, null, null, null, weekly(slots), null, null, null);
        }

        public static Schedule onSiteDuty(String id, String name, Map<DayOfWeek, Slot> slots) {
            return new Schedule("DUTY", id, name, null, null, null, weekly(slots), "ON_SITE", null, null);
        }

        public static Schedule onCallDuty(String id, String name, Map<DayOfWeek, Slot> slots) {
            return new Schedule("DUTY", id, name, null, null, null, weekly(slots), "ON_CALL", null, null);
        }

        public static Schedule rotating(String id, String name, String cycleStart, List<Map<DayOfWeek, Slot>> weeks) {
            if (weeks.size() < 2) throw new IllegalArgumentException("Escribe al menos dos semanas separadas por «/».");
            if (weeks.stream().allMatch(Map::isEmpty)) throw new IllegalArgumentException("Introduce el turno de al menos un día.");
            try {
                LocalDate start = LocalDate.parse(required(cycleStart, "inicio del ciclo"));
                if (start.getDayOfWeek() != DayOfWeek.MONDAY) throw new IllegalArgumentException("El ciclo debe empezar en lunes.");
                return new Schedule("ROTATING", id, name, null, null, null, null, null, start.toString(),
                        weeks.stream().map(Map::copyOf).toList());
            } catch (DateTimeParseException error) {
                throw new IllegalArgumentException("Introduce el inicio del ciclo con el formato AAAA-MM-DD.", error);
            }
        }

        private static Map<DayOfWeek, Slot> weekly(Map<DayOfWeek, Slot> slots) {
            if (slots.isEmpty()) throw new IllegalArgumentException("Introduce el turno de al menos un día.");
            return Map.copyOf(slots);
        }
    }

    public record Holiday(String date, String name) {
        public Holiday {
            name = required(name, "nombre del festivo");
            try {
                date = LocalDate.parse(required(date, "fecha")).toString();
            } catch (DateTimeParseException error) {
                throw new IllegalArgumentException("Introduce la fecha del festivo con el formato AAAA-MM-DD.", error);
            }
        }
    }

    public record Assignment(String employeeId, String scheduleId, String validFrom, String validThrough) {
        public Assignment {
            employeeId = required(employeeId, "código de empleado");
            scheduleId = required(scheduleId, "código de horario");
            try {
                LocalDate from = LocalDate.parse(required(validFrom, "desde"));
                LocalDate through = LocalDate.parse(required(validThrough, "hasta"));
                if (through.isBefore(from)) throw new IllegalArgumentException("La fecha final debe ser igual o posterior a la inicial.");
                validFrom = from.toString();
                validThrough = through.toString();
            } catch (DateTimeParseException error) {
                throw new IllegalArgumentException("Introduce fechas válidas con el formato AAAA-MM-DD.", error);
            }
        }
    }

    public record Rename(String employeeId, String name) {
        public Rename {
            employeeId = required(employeeId, "código de empleado");
            name = required(name, "nombre del empleado");
        }
    }

    public record EndAssignment(String employeeId, String validFrom, String validThrough) {
        public EndAssignment {
            employeeId = required(employeeId, "código de empleado");
            try {
                validFrom = LocalDate.parse(required(validFrom, "desde")).toString();
                validThrough = LocalDate.parse(required(validThrough, "hasta")).toString();
            } catch (DateTimeParseException error) {
                throw new IllegalArgumentException("Introduce fechas válidas con el formato AAAA-MM-DD.", error);
            }
        }
    }

    public record Change(String at, String subject, String subjectId, String type, String detail) {
        public String describe() {
            return at + " · " + subject + " " + subjectId + " · " + type + " · " + detail;
        }
    }
}
