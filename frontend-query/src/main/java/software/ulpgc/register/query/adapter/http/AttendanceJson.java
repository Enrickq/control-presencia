package software.ulpgc.register.query.adapter.http;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import software.ulpgc.register.query.model.*;
import software.ulpgc.register.query.port.QueryException;

import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class AttendanceJson {
    private final ObjectMapper mapper = new ObjectMapper();

    DailyIndicators indicators(String body) {
        JsonNode row = document(body);
        if (!row.path("status").isTextual()) throw invalid();
        return new DailyIndicators(row.path("expectedMinutes").asLong(), row.path("workedMinutes").asLong(),
                row.path("lateMinutes").asLong(), row.path("earlyMinutes").asLong(),
                row.path("balanceMinutes").asLong(), row.path("status").textValue(), incidents(row));
    }

    List<Punch> punches(String body) {
        JsonNode rows = document(body);
        if (!rows.isArray()) throw invalid();
        List<Punch> result = new ArrayList<>();
        try {
            for (JsonNode row : rows)
                result.add(new Punch(Instant.parse(row.path("timestamp").asText()), row.path("placeId").asText(),
                        Punch.Type.valueOf(row.path("type").asText())));
        } catch (DateTimeException | IllegalArgumentException error) {
            throw invalid();
        }
        return result;
    }

    QueryException httpError(int status, String body) {
        if (status != 400) return new QueryException("El servidor respondió con HTTP " + status + ".");
        String message = parsedOrEmpty(body).path("message").asText("");
        return new QueryException(switch (message) {
            case "Employee does not exist" -> "El empleado no está registrado.";
            case "No active schedule assignment" -> "El empleado no tiene horario asignado para esa fecha.";
            default -> "El servidor rechazó los datos de la consulta (HTTP 400).";
        });
    }

    private static Optional<List<String>> incidents(JsonNode row) {
        if (!row.has("incidents")) return Optional.empty();
        List<String> codes = new ArrayList<>();
        row.get("incidents").forEach(code -> codes.add(code.asText()));
        return Optional.of(codes);
    }

    private JsonNode document(String body) {
        JsonNode node = parsedOrEmpty(body);
        if (node.isMissingNode()) throw invalid();
        return node;
    }

    private JsonNode parsedOrEmpty(String body) {
        try {
            JsonNode node = mapper.readTree(body);
            return node == null ? mapper.missingNode() : node;
        } catch (JsonProcessingException error) {
            return mapper.missingNode();
        }
    }

    private static QueryException invalid() {
        return new QueryException("La respuesta del servidor no tiene el formato esperado.");
    }
}
