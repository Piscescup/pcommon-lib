package io.github.piscescup.pcommon.lang.validation;

import org.junit.jupiter.api.Test;

import static io.github.piscescup.pcommon.lang.validation.StateValidation.checkState;
import static io.github.piscescup.pcommon.lang.validation.StateValidation.checkStateOrThrow;
import static org.junit.jupiter.api.Assertions.*;

class StateValidationTest {
    @Test
    void validStatesDoNotFormatMessagesOrConstructExceptions() {
        checkState(true);
        checkState(true, "ignored");
        checkState(true, "%d", "not a number");
        checkState(true, () -> fail("message evaluated"));
        checkStateOrThrow(true, () -> fail("exception constructed"));
    }

    @Test
    void invalidStatesPreserveTheMessageOrSuppliedException() {
        assertThrows(IllegalStateException.class, () -> checkState(false));
        assertNull(assertThrows(IllegalStateException.class, () -> checkState(false, (String) null)).getMessage());
        assertEquals("null", assertThrows(IllegalStateException.class, () -> checkState(false, "null")).getMessage());
        assertEquals("text", assertThrows(IllegalStateException.class,
            () -> checkState(false, "text")).getMessage());
        assertEquals("lazy", assertThrows(IllegalStateException.class,
            () -> checkState(false, () -> "lazy")).getMessage());
        assertEquals("item missing", assertThrows(IllegalStateException.class,
            () -> checkState(false, "%s missing", "item")).getMessage());
        var failure = new UnsupportedOperationException();
        assertSame(failure, assertThrows(UnsupportedOperationException.class,
            () -> checkStateOrThrow(false, () -> failure)));
    }
}
