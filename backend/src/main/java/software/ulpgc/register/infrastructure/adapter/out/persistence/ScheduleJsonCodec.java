package software.ulpgc.register.infrastructure.adapter.out.persistence;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import software.ulpgc.register.domain.model.schedule.ContinuousSchedule;
import software.ulpgc.register.domain.model.schedule.DutyMode;
import software.ulpgc.register.domain.model.schedule.DutySchedule;
import software.ulpgc.register.domain.model.schedule.RotatingSchedule;
import software.ulpgc.register.domain.model.schedule.Schedule;
import software.ulpgc.register.domain.model.schedule.ShiftSchedule;
import software.ulpgc.register.domain.model.schedule.SplitSchedule;
import software.ulpgc.register.domain.model.schedule.TimeSlot;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.StreamSupport;

public final class ScheduleJsonCodec {
    private final ObjectMapper mapper = new ObjectMapper();

    public ObjectNode encode(Schedule schedule) {
        ObjectNode json = mapper.createObjectNode();
        json.put("id", schedule.id());
        json.put("name", schedule.name());
        switch (schedule) {
            case ContinuousSchedule continuous -> continuous(json, continuous);
            case SplitSchedule split -> split(json, split);
            case ShiftSchedule shift -> weekly(json, "SHIFT", shift.weeklySlots());
            case RotatingSchedule rotating -> rotating(json, rotating);
            case DutySchedule duty -> duty(json, duty);
            default -> throw new IllegalArgumentException("Unsupported schedule type");
        }
        return json;
    }

    private void continuous(ObjectNode json, ContinuousSchedule schedule) {
        json.put("type", "CONTINUOUS");
        json.set("slot", encodeSlot(schedule.slot()));
        json.set("workingDays", encodeDays(schedule.workingDays()));
    }

    private void split(ObjectNode json, SplitSchedule schedule) {
        json.put("type", "SPLIT");
        json.set("slots", encodeSlots(schedule.slots()));
        json.set("workingDays", encodeDays(schedule.workingDays()));
    }

    private void rotating(ObjectNode json, RotatingSchedule schedule) {
        json.put("type", "ROTATING");
        json.put("cycleStart", schedule.cycleStart().toString());
        ArrayNode weeks = json.putArray("weeks");
        schedule.weeks().forEach(week -> weeks.add(encodeWeeklySlots(week)));
    }

    private void duty(ObjectNode json, DutySchedule schedule) {
        weekly(json, "DUTY", schedule.weeklySlots());
        json.put("mode", schedule.mode().name());
    }

    private void weekly(ObjectNode json, String type, Map<DayOfWeek, TimeSlot> slots) {
        json.put("type", type);
        json.set("weeklySlots", encodeWeeklySlots(slots));
    }

    public Schedule decode(JsonNode json) {
        String id = json.path("id").asText();
        String name = json.path("name").asText();
        return switch (json.path("type").asText()) {
            case "CONTINUOUS" -> new ContinuousSchedule(id, name, decodeSlot(json.path("slot")), decodeDays(json.path("workingDays")));
            case "SPLIT" -> new SplitSchedule(id, name, decodeSlots(json.path("slots")), decodeDays(json.path("workingDays")));
            case "SHIFT" -> new ShiftSchedule(id, name, decodeWeeklySlots(json.path("weeklySlots")));
            case "DUTY" -> new DutySchedule(id, name, decodeWeeklySlots(json.path("weeklySlots")),
                    DutyMode.valueOf(json.path("mode").asText()));
            case "ROTATING" -> new RotatingSchedule(id, name, LocalDate.parse(json.path("cycleStart").asText()),
                    StreamSupport.stream(json.path("weeks").spliterator(), false).map(this::decodeWeeklySlots).toList());
            default -> throw new IllegalArgumentException("Unsupported schedule type in storage");
        };
    }

    private ObjectNode encodeSlot(TimeSlot slot) {
        ObjectNode json = mapper.createObjectNode();
        json.put("start", slot.start().toString());
        json.put("end", slot.end().toString());
        return json;
    }

    private ArrayNode encodeSlots(List<TimeSlot> slots) {
        ArrayNode json = mapper.createArrayNode();
        slots.forEach(slot -> json.add(encodeSlot(slot)));
        return json;
    }

    private ObjectNode encodeWeeklySlots(Map<DayOfWeek, TimeSlot> slots) {
        ObjectNode json = mapper.createObjectNode();
        slots.forEach((day, slot) -> json.set(day.name(), encodeSlot(slot)));
        return json;
    }

    private ArrayNode encodeDays(Set<DayOfWeek> days) {
        ArrayNode json = mapper.createArrayNode();
        days.stream().sorted().forEach(day -> json.add(day.name()));
        return json;
    }

    private TimeSlot decodeSlot(JsonNode json) {
        return new TimeSlot(LocalTime.parse(json.path("start").asText()), LocalTime.parse(json.path("end").asText()));
    }

    private List<TimeSlot> decodeSlots(JsonNode json) {
        return StreamSupport.stream(json.spliterator(), false).map(this::decodeSlot).toList();
    }

    private Set<DayOfWeek> decodeDays(JsonNode json) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        json.forEach(day -> days.add(DayOfWeek.valueOf(day.asText())));
        return days;
    }

    private Map<DayOfWeek, TimeSlot> decodeWeeklySlots(JsonNode json) {
        Map<DayOfWeek, TimeSlot> slots = new EnumMap<>(DayOfWeek.class);
        json.fields().forEachRemaining(entry -> slots.put(DayOfWeek.valueOf(entry.getKey()), decodeSlot(entry.getValue())));
        return slots;
    }
}
