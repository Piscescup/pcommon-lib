package io.github.piscescup.pcommon.lang.reflect;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class AccessorTest {
    @Test
    void operatesAsBothAnAccessorAndAFunction() {
        Accessor<String, Integer> length = String::length;
        Function<String, Integer> function = length;
        assertEquals(5, length.get("Alice"));
        assertEquals(5, function.apply("Alice"));
        assertEquals(List.of(3, 5), List.of("Bob", "Alice").stream().map(length).toList());
    }

    @Test
    void compositionsKeepTheAccessorTypeAndRunOnceInOrder() {
        var calls = new StringBuilder();
        Accessor<CharSequence, Integer> length = text -> {
            calls.append("read");
            return text.length();
        };
        Function<Number, String> before = value -> {
            calls.append("before-");
            return value.toString();
        };
        Function<Number, String> after = value -> {
            calls.append("-after");
            return "length=" + value;
        };
        Accessor<Integer, Integer> composed = length.compose(before);
        Accessor<Integer, CharSequence> formatted = composed.andThen(after);
        assertTrue(calls.isEmpty());
        assertEquals("length=3", formatted.get(123));
        assertEquals("before-read-after", calls.toString());
    }

    @Test
    void bindsTheTargetAndReadsItsCurrentValueOnEveryCall() {
        var target = new StringBuilder("A");
        Accessor<StringBuilder, String> read = StringBuilder::toString;
        Supplier<String> bound = read.bind(target);
        target.append("B");
        assertEquals("AB", bound.get());
        target.append("C");
        assertEquals("ABC", bound.get());
    }

    @Test
    void narrowsUnknownResultsAtReadTimeAndAcceptsBoxedPrimitives() {
        Accessor<Object, ?> value = input -> input;
        Accessor<Object, String> text = value.checked(String.class);
        assertEquals("hello", text.get("hello"));
        assertNull(text.get(null));
        assertThrows(ClassCastException.class, () -> text.get(42));

        Accessor<Object, Integer> number = value.checked(int.class);
        assertEquals(42, number.get(42));
        assertNull(number.get(null));
        assertThrows(ClassCastException.class, () -> number.get(42L));
    }

    @Test
    void fallbacksHandleOnlyNullValuesAndAreLazy() {
        var reads = new AtomicInteger();
        var replacements = new AtomicInteger();
        Accessor<String, String> value = input -> {
            reads.incrementAndGet();
            return input;
        };
        var fixed = value.orElse("unknown");
        var lazy = value.orElseGet(() -> "fallback-" + replacements.incrementAndGet());
        assertEquals(0, reads.get());
        assertEquals("", fixed.get(""));
        assertEquals("unknown", fixed.get(null));
        assertEquals("present", lazy.get("present"));
        assertEquals(0, replacements.get());
        assertEquals("fallback-1", lazy.get(null));
        assertEquals("fallback-2", lazy.get(null));
        assertEquals(5, reads.get());
        assertNull(value.orElse(null).get(null));
        assertNull(value.orElseGet(() -> null).get(null));
        assertEquals("null", value.andThen(String::valueOf).get(null));
    }

    @Test
    void fallbacksAndCompositionPreserveTheOriginalFailure() {
        var failure = new IllegalStateException("broken");
        Accessor<String, String> faulty = input -> {
            throw failure;
        };
        var chain = faulty.orElse("none").orElseGet(() -> fail("unexpected fallback"))
            .andThen(text -> fail("unexpected transformation"));
        assertSame(failure, assertThrows(IllegalStateException.class, () -> chain.get("input")));
    }

    @Test
    void rejectsNullConfigurationBeforeReading() {
        Accessor<String, String> unused = target -> fail("unexpected read");
        assertThrows(NullPointerException.class, () -> unused.checked(null));
        assertThrows(NullPointerException.class, () -> unused.bind(null));
        assertThrows(NullPointerException.class, () -> unused.orElseGet(null));
        assertThrows(NullPointerException.class, () -> unused.andThen(null));
        assertThrows(NullPointerException.class, () -> unused.compose(null));
    }
}
