package software.ulpgc.register.domain.model.calendar;

import java.time.LocalDate;
import java.util.Objects;

public record Holiday(LocalDate date, String name) {

    public Holiday {
        Objects.requireNonNull(date, "Holiday date is required");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Holiday name is required");
        }
    }
}
