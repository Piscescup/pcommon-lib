package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.BinEntry;
import io.github.piscescup.pcommon.lang.entry.TriEntry;
import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class FunctionTest {
    @Test
    void tupledFunctionsReadEntriesInOrder() {
        BinFunction<String, String, String> join = String::concat;
        TriFunction<String, String, String, String> joinThree = (a, b, c) -> a + b + c;
        assertEquals("ab", join.tupled().apply(new BinEntry<>("a", "b")));
        assertEquals("abc", joinThree.tupled().apply(new TriEntry<>("a", "b", "c")));
    }

    @Test
    void memoizationUsesAllEntryComponents() {
        QuinFunction<Integer, Integer, Integer, Integer, Integer, Object> create =
            (a, b, c, d, e) -> new Object();
        var cached = create.memorized();
        var first = cached.apply(1, 2, 3, 4, 5);
        assertSame(first, cached.apply(1, 2, 3, 4, 5));
        assertNotSame(first, cached.apply(1, 2, 3, 4, 6));
    }

    @Test
    void pairAcceptsExtendedBinaryCallbacks() {
        var pair = Pair.of("a", "b");
        BinFunction<String, String, String> join = String::concat;
        assertEquals("ab", pair.apply(join));

        Map<String, String> result = new HashMap<>();
        BinConsumer<String, String> put = result::put;
        pair.accept(put);
        assertEquals(Map.of("a", "b"), result);
    }

    @Test
    void memoizesNullInputsSeparatelyFromEqualNonNullInputs() {
        var calls = new AtomicInteger();
        UnaryOperator<String> label = value -> {
            calls.incrementAndGet();
            return value == null ? "missing" : value;
        };
        var cached = label.memorized();
        assertSame(cached, cached.memorized());
        assertTrue(cached.isMemorized());
        assertEquals("missing", cached.apply(null));
        assertEquals("text", cached.apply(new String("text")));
        assertEquals("text", cached.apply(new String("text")));
        assertEquals("missing", cached.apply(null));
        assertEquals(2, calls.get());
    }

    @Test
    void retriesNullResultsAndFailuresBeforeCachingASuccess() {
        var calls = new AtomicInteger();
        var failure = new IllegalArgumentException("invalid");
        UnaryOperator<String> load = key -> switch (calls.incrementAndGet()) {
            case 1 -> null;
            case 2 -> throw failure;
            default -> "ready";
        };
        var cached = load.memorized();
        assertNull(cached.apply("key"));
        assertSame(failure, assertThrows(IllegalArgumentException.class, () -> cached.apply("key")));
        assertEquals("ready", cached.apply("key"));
        assertEquals("ready", cached.apply("key"));
        assertEquals(3, calls.get());
    }

    @Test
    void validatesConstantsAtCreationAcrossAllArities() {
        assertThrows(NullPointerException.class, () -> UnaryOperator.constant(null));
        assertThrows(NullPointerException.class, () -> BinFunction.constant(null));
        assertThrows(NullPointerException.class, () -> TriFunction.constant(null));
        assertThrows(NullPointerException.class, () -> QuadFunction.constant(null));
        assertThrows(NullPointerException.class, () -> QuinFunction.constant(null));
        assertEquals("fixed", QuadFunction.constant("fixed").apply(1, 2, 3, 4));
        assertEquals("fixed", QuinFunction.constant("fixed").apply(1, 2, 3, 4, 5));
    }
}
