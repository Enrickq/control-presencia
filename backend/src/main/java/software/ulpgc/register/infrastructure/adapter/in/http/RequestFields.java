package software.ulpgc.register.infrastructure.adapter.in.http;

final class RequestFields {

    private RequestFields() {
    }

    static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value.trim();
    }

    static String identifier(String value, String field) {
        if (value != null && value.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException(field + " must not contain control characters");
        }
        return required(value, field);
    }
}
