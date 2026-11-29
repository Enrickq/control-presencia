package software.ulpgc.register.model;

import org.junit.jupiter.api.Test;
import software.ulpgc.register.domain.model.Employee;
import software.ulpgc.register.domain.model.schedule.ScheduleAssignment;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModificationModelTest {

    private static final LocalDate DECEMBER_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DECEMBER_15 = LocalDate.of(2026, 12, 15);
    private static final LocalDate DECEMBER_31 = LocalDate.of(2026, 12, 31);
    private final ScheduleAssignment december = new ScheduleAssignment("EMP-1", "OFFICE", DECEMBER_1, DECEMBER_31);

    @Test
    void renamingKeepsTheIdentifierAndReturnsANewEmployee() {
        Employee original = new Employee("EMP-1", "Ana");

        Employee renamed = original.renamedTo("  Ana María ");

        assertThat(renamed).isEqualTo(new Employee("EMP-1", "Ana María"));
        assertThat(original.name()).isEqualTo("Ana");
    }

    @Test
    void renamingToABlankNameIsRejected() {
        assertThatThrownBy(() -> new Employee("EMP-1", "Ana").renamedTo(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Employee name is required");
    }

    @Test
    void anAssignmentCanEndEarlierWithinItsPeriod() {
        ScheduleAssignment ended = december.endingOn(DECEMBER_15);

        assertThat(ended.validThrough()).isEqualTo(DECEMBER_15);
        assertThat(ended.validFrom()).isEqualTo(DECEMBER_1);
        assertThat(december.validThrough()).isEqualTo(DECEMBER_31);
    }

    @Test
    void anAssignmentCannotEndOutsideItsPeriod() {
        assertThatThrownBy(() -> december.endingOn(DECEMBER_1.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> december.endingOn(DECEMBER_31.plusDays(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("New end must fall within the current assignment");
    }
}
