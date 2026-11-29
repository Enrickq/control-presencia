package software.ulpgc.register.infrastructure.adapter.in.http;

public record AssignmentDto(String employeeId, String scheduleId, String validFrom, String validThrough) {
}
