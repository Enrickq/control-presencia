package software.ulpgc.register.infrastructure.adapter.in.http;

import software.ulpgc.register.domain.model.schedule.ContinuousSchedule;
import software.ulpgc.register.domain.model.schedule.DutyMode;
import software.ulpgc.register.domain.model.schedule.DutySchedule;
import software.ulpgc.register.domain.model.schedule.RotatingSchedule;
import software.ulpgc.register.domain.model.schedule.Schedule;
import software.ulpgc.register.domain.model.schedule.ShiftSchedule;
import software.ulpgc.register.domain.model.schedule.SplitSchedule;
import software.ulpgc.register.domain.model.schedule.TimeSlot;
import software.ulpgc.register.infrastructure.adapter.in.http.ScheduleDto.SlotDto;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static software.ulpgc.register.infrastructure.adapter.in.http.RequestFields.required;

final class ScheduleMapper {

    private ScheduleMapper() {
    }

    static Schedule fromDto(ScheduleDto dto) {
        if (dto == null) throw new IllegalArgumentException("Schedule body is required");
        String type = required(dto.type(), "type").toUpperCase(Locale.ROOT);
        return switch (type) {
            case "CONTINUOUS" -> new ContinuousSchedule(dto.id(), dto.name(), slotOf(dto.slot()), daysOf(dto.workingDays()));
            case "SPLIT" -> new SplitSchedule(dto.id(), dto.name(), slotsOf(dto.slots()), daysOf(dto.workingDays()));
            case "SHIFT" -> new ShiftSchedule(dto.id(), dto.name(), weeklySlotsOf(dto.weeklySlots()));
            case "DUTY" -> new DutySchedule(dto.id(), dto.name(), weeklySlotsOf(dto.weeklySlots()), modeOf(dto.mode()));
            case "ROTATING" -> new RotatingSchedule(dto.id(), dto.name(), dateOf(dto.cycleStart()), weeksOf(dto.weeks()));
            default -> throw new IllegalArgumentException("Unsupported schedule type: " + type);
        };
    }

    static ScheduleDto toDto(Schedule schedule) {
        return switch (schedule) {
            case ContinuousSchedule s -> new ScheduleDto("CONTINUOUS", s.id(), s.name(), toDto(s.slot()), null, namesOf(s.workingDays()), null, null, null, null);
            case SplitSchedule s -> new ScheduleDto("SPLIT", s.id(), s.name(), null, toDtos(s.slots()), namesOf(s.workingDays()), null, null, null, null);
            case ShiftSchedule s -> new ScheduleDto("SHIFT", s.id(), s.name(), null, null, null, toDtos(s.weeklySlots()), null, null, null);
            case RotatingSchedule s -> new ScheduleDto("ROTATING", s.id(), s.name(), null, null, null, null, null,
                    s.cycleStart().toString(), s.weeks().stream().map(ScheduleMapper::toDtos).toList());
            case DutySchedule s -> new ScheduleDto("DUTY", s.id(), s.name(), null, null, null, toDtos(s.weeklySlots()), s.mode().name(), null, null);
            default -> throw new IllegalArgumentException("Unsupported schedule type");
        };
    }

    private static TimeSlot slotOf(SlotDto dto) {
        if (dto == null) throw new IllegalArgumentException("Schedule slot is required");
        try {
            return new TimeSlot(LocalTime.parse(required(dto.start(), "start")), LocalTime.parse(required(dto.end(), "end")));
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Invalid time. Expected HH:mm", e);
        }
    }

    private static List<TimeSlot> slotsOf(List<SlotDto> slots) {
        if (slots == null) throw new IllegalArgumentException("Schedule slots are required");
        return slots.stream().map(ScheduleMapper::slotOf).toList();
    }

    private static Set<DayOfWeek> daysOf(List<String> days) {
        if (days == null) throw new IllegalArgumentException("Working days are required");
        return days.stream()
                .map(ScheduleMapper::dayOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(DayOfWeek.class)));
    }

    private static Map<DayOfWeek, TimeSlot> weeklySlotsOf(Map<String, SlotDto> slots) {
        if (slots == null) throw new IllegalArgumentException("Weekly slots are required");
        Map<DayOfWeek, TimeSlot> result = new EnumMap<>(DayOfWeek.class);
        slots.forEach((day, slot) -> result.put(dayOf(day), slotOf(slot)));
        return result;
    }

    private static List<Map<DayOfWeek, TimeSlot>> weeksOf(List<Map<String, SlotDto>> weeks) {
        if (weeks == null) throw new IllegalArgumentException("Rotation weeks are required");
        return weeks.stream().map(ScheduleMapper::weeklySlotsOf).toList();
    }

    private static LocalDate dateOf(String value) {
        try {
            return LocalDate.parse(required(value, "cycleStart"));
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Invalid cycleStart. Expected YYYY-MM-DD", e);
        }
    }

    private static DutyMode modeOf(String value) {
        try {
            return DutyMode.valueOf(required(value, "mode").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("mode must be ON_SITE or ON_CALL", e);
        }
    }

    private static DayOfWeek dayOf(String value) {
        try {
            return DayOfWeek.valueOf(required(value, "day").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid working day: " + value, e);
        }
    }

    private static SlotDto toDto(TimeSlot slot) {
        return new SlotDto(slot.start().toString(), slot.end().toString());
    }

    private static List<SlotDto> toDtos(List<TimeSlot> slots) {
        return slots.stream().map(ScheduleMapper::toDto).toList();
    }

    private static Map<String, SlotDto> toDtos(Map<DayOfWeek, TimeSlot> slots) {
        Map<String, SlotDto> result = new TreeMap<>();
        slots.forEach((day, slot) -> result.put(day.name(), toDto(slot)));
        return result;
    }

    private static List<String> namesOf(Set<DayOfWeek> days) {
        return days.stream().sorted().map(DayOfWeek::name).toList();
    }
}
