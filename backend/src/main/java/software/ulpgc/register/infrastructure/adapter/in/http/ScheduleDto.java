package software.ulpgc.register.infrastructure.adapter.in.http;

import java.util.List;
import java.util.Map;

public record ScheduleDto(
        String type,
        String id,
        String name,
        SlotDto slot,
        List<SlotDto> slots,
        List<String> workingDays,
        Map<String, SlotDto> weeklySlots,
        String mode,
        String cycleStart,
        List<Map<String, SlotDto>> weeks
) {

    public record SlotDto(String start, String end) {
    }
}
