package io.github.piscescup.pcommon.lang.validation;

import io.github.piscescup.pcommon.lang.range.Range;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

class ArgumentValidationTest {
    @Test
    void validatesTextAndOnlyBuildsFailureMessagesOnDemand() {
        ArgumentValidation.requiresNotBlank(new StringBuilder(" ok "), () -> fail("message evaluated"));
        assertThrows(IllegalArgumentException.class, () -> ArgumentValidation.requiresNotBlank(null));
        assertThrows(IllegalArgumentException.class, () -> ArgumentValidation.requiresNotBlank(""));
        var failure = assertThrows(IllegalArgumentException.class,
                () -> ArgumentValidation.requiresNotBlank("\t\u2003", () -> "blank"));
        assertEquals("blank", failure.getMessage());
    }

    @Test
    void validatesGenericValuesUsingTheDeclaredRange() {
        var start = LocalDate.of(2026, 1, 1);
        var end = start.plusMonths(1);
        var month = Range.closedOpen(start, end);
        ArgumentValidation.requiresInRange(start, month, () -> fail("message evaluated"));
        var failure = assertThrows(IllegalArgumentException.class,
                () -> ArgumentValidation.requiresInRange(end, month, "outside"));
        assertEquals("outside", failure.getMessage());
        ArgumentValidation.requiresInRange(2, Range.closed(4, 1, Comparator.reverseOrder()));
        assertThrows(IllegalArgumentException.class, () -> ArgumentValidation.requiresInRange(null, month));
        assertThrows(IllegalArgumentException.class, () -> ArgumentValidation.requiresInRange(3, Range.empty()));
    }
}
