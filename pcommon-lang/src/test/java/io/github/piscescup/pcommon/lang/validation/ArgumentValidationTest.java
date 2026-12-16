package io.github.piscescup.pcommon.lang.validation;

import io.github.piscescup.pcommon.lang.range.Range;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.function.Supplier;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.*;
import static org.junit.jupiter.api.Assertions.*;

class ArgumentValidationTest {
    @Test
    void booleanGuardsRejectOnlyTheOppositeValue() {
        requiresTrue(true);
        requiresFalse(false);
        requiresFalse(false, "unexpected");
        assertThrows(IllegalArgumentException.class, () -> requiresTrue(false));
        assertThrows(IllegalArgumentException.class, () -> requiresFalse(true));
        assertEquals("unexpected", assertThrows(IllegalArgumentException.class,
            () -> requiresFalse(true, "unexpected")).getMessage());
    }

    @Test
    void integerOverloadsPreserveBoundsAndFailureMessages() {
        requiresPositive(Integer.MAX_VALUE);
        requiresNegative(Integer.MIN_VALUE);
        requiresPositive(1, "positive");
        requiresNegative(-1, "negative");
        requiresInRange(-1, -1, 0, "excluded");
        requiresInClosedRange(0, -1, 0, "included");
        assertEquals("zero", assertThrows(IllegalArgumentException.class,
            () -> requiresPositive(0, () -> "zero")).getMessage());
        assertEquals("zero", assertThrows(IllegalArgumentException.class,
            () -> requiresNegative(0, () -> "zero")).getMessage());
        assertEquals("outside", assertThrows(IllegalArgumentException.class,
            () -> requiresInClosedRange(-2, -1, 0, "outside")).getMessage());
    }

    @ParameterizedTest
    @ValueSource(longs = {Long.MIN_VALUE, -1, 0, 1, Long.MAX_VALUE})
    void signChecksHandleZeroAndBothLongExtremes(long value) {
        if (value > 0) {
            requiresPositive(value);
            assertThrows(IllegalArgumentException.class, () -> requiresNonPositive(value));
        } else {
            assertThrows(IllegalArgumentException.class, () -> requiresPositive(value));
            requiresNonPositive(value);
        }
        if (value < 0) {
            requiresNegative(value);
            assertThrows(IllegalArgumentException.class, () -> requiresNonNegative(value));
        } else {
            assertThrows(IllegalArgumentException.class, () -> requiresNegative(value));
            requiresNonNegative(value);
        }
    }

    @Test
    void distinguishesClosedAndHalfOpenRangesWithoutOverflow() {
        requiresInRange(Long.MIN_VALUE, Long.MIN_VALUE, Long.MAX_VALUE);
        requiresInClosedRange(Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE);
        assertThrows(IllegalArgumentException.class,
            () -> requiresInRange(Long.MAX_VALUE, Long.MIN_VALUE, Long.MAX_VALUE));
        requiresInRange(-2, -2, 0);
        requiresInClosedRange(1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> requiresInRange(1, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> requiresInRange(-3, -2, 0));
        assertThrows(IllegalArgumentException.class, () -> requiresInClosedRange(2, 3, 1));
        assertThrows(IllegalArgumentException.class, () -> requiresInClosedRange(2, 0, 1));
    }

    @Test
    void integerAndBooleanChecksOnlyEvaluateMessagesOnFailure() {
        Supplier<String> unused = () -> fail("Unexpected message evaluation");
        requiresPositive(1, unused);
        requiresNegative(-1, unused);
        requiresNonPositive(0);
        requiresNonNegative(0);
        requiresInRange(2, 2, 3, unused);
        requiresInClosedRange(3, 2, 3, unused);
        requiresTrue(true, unused);
        requiresFalse(false, unused);
        assertThrows(IllegalArgumentException.class, () -> requiresPositive(0));
        assertThrows(IllegalArgumentException.class, () -> requiresNegative(0));
        assertEquals("positive", assertThrows(IllegalArgumentException.class,
            () -> requiresPositive(-1, "positive")).getMessage());
        assertEquals("negative", assertThrows(IllegalArgumentException.class,
            () -> requiresNegative(1, "negative")).getMessage());
        assertEquals("excluded", assertThrows(IllegalArgumentException.class,
            () -> requiresInRange(3, 2, 3, "excluded")).getMessage());
        assertEquals("outside", assertThrows(IllegalArgumentException.class,
            () -> requiresInClosedRange(4, 2, 3, () -> "outside")).getMessage());
        assertEquals("unexpected", assertThrows(IllegalArgumentException.class,
            () -> requiresFalse(true, () -> "unexpected")).getMessage());
    }

    @Test
    void validatesTextAndOnlyBuildsFailureMessagesOnDemand() {
        requiresNotBlank(" x ");
        requiresNotBlank(new StringBuilder("ok"), "empty");
        assertEquals("missing", assertThrows(IllegalArgumentException.class,
            () -> requiresNotBlank(null, () -> "missing")).getMessage());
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
        requiresInRange(end.minusDays(1), month, "outside");
        ArgumentValidation.requiresInRange(start, month, () -> fail("message evaluated"));
        var failure = assertThrows(IllegalArgumentException.class,
                () -> ArgumentValidation.requiresInRange(end, month, "outside"));
        assertEquals("outside", failure.getMessage());
        ArgumentValidation.requiresInRange(2, Range.closed(4, 1, Comparator.reverseOrder()));
        assertThrows(IllegalArgumentException.class, () -> ArgumentValidation.requiresInRange(null, month));
        assertThrows(IllegalArgumentException.class, () -> ArgumentValidation.requiresInRange(3, Range.empty()));
    }
}
