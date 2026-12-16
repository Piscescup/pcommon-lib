package io.github.piscescup.pcommon.lang.validation;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.*;
import static org.junit.jupiter.api.Assertions.*;

class NullValidationTest {
    @Test
    void nullPredicatesAndFallbacksTreatEmptyTextAsPresent() {
        assertTrue(isNull(null));
        assertFalse(nonNull(null));
        assertFalse(isNull(""));
        assertTrue(nonNull(""));
        assertEquals("", requireNonNullOrElse("", "fallback"));
    }

    @Test
    void evaluatesFallbacksOnlyWhenTheValueIsMissing() {
        Supplier<String> unused = () -> fail("fallback evaluated");
        assertSame("value", requireNonNull("value", unused));
        assertSame("value", requireNonNullOrElse("value", unused));
        assertSame("value", requireNonNullOrThrow("value", () -> fail("exception created")));
        assertEquals("fallback", requireNonNullOrElse(null, "fallback"));
        assertEquals("fallback", requireNonNullOrElse((String) null, () -> "fallback"));
        var failure = new IllegalStateException("missing");
        assertSame(failure, assertThrows(IllegalStateException.class,
            () -> requireNonNullOrThrow(null, () -> failure)));
        assertThrows(NullPointerException.class, () -> requireNonNullOrThrow(null, null));
    }

    @Test
    void nullMessageSuppliersAndNullMessagesUseTheSameDefault() {
        var defaultMessage = assertThrows(NullPointerException.class, () -> requireNonNull(null)).getMessage();
        assertEquals(defaultMessage, assertThrows(NullPointerException.class,
            () -> requireNonNull(null, (String) null)).getMessage());
        assertEquals(defaultMessage, assertThrows(NullPointerException.class,
            () -> requireNonNull(null, (Supplier<String>) null)).getMessage());
        assertEquals(defaultMessage, assertThrows(NullPointerException.class,
            () -> requireNonNull(null, () -> null)).getMessage());
        assertEquals("custom", assertThrows(NullPointerException.class,
            () -> requireNonNull(null, () -> "custom")).getMessage());
    }

    @Test
    void distinguishesMissingAndEmptyIterables() {
        assertTrue(isNullOrContainsNull(null));
        assertTrue(isNullOrContainsNull(Arrays.asList("a", null)));
        assertFalse(isNullOrContainsNull(List.of()));
        assertFalse(isNullOrContainsNull(List.of("a", "b")));
    }

    @Test
    void usesTheSameMessageForMissingContainersAndElements() {
        for (String message : new String[]{"custom", null}) {
            String iterableMessage = message == null ? "Iterable must not contain null elements" : message;
            String arrayMessage = message == null ? "Array must not contain null elements" : message;
            assertEquals(iterableMessage, assertThrows(NullPointerException.class,
                () -> requireAllNonNull((Iterable<?>) null, message)).getMessage());
            assertEquals(iterableMessage, assertThrows(NullPointerException.class,
                () -> requireAllNonNull(Arrays.asList("ok", null), message)).getMessage());
            assertEquals(arrayMessage, assertThrows(NullPointerException.class,
                () -> requireAllNonNull((Object[]) null, message)).getMessage());
            assertEquals(arrayMessage, assertThrows(NullPointerException.class,
                () -> requireAllNonNull(new Object[]{"ok", null}, message)).getMessage());
        }
    }

    @Test
    void returnsTheOriginalContainerAndUsesTheDefaultMessageWhenOmitted() {
        var values = List.of("a", "b");
        var array = values.toArray();
        assertSame(values, requireAllNonNull(values));
        assertSame(array, requireAllNonNull(array));
        assertEquals("Array must not contain null elements", assertThrows(NullPointerException.class,
            () -> requireAllNonNull((Object[]) null)).getMessage());
        assertEquals("Iterable must not contain null elements", assertThrows(NullPointerException.class,
            () -> requireAllNonNull((Iterable<?>) null)).getMessage());
    }
}
