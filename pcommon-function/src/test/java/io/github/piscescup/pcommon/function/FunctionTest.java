package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.entry.BinEntry;
import io.github.piscescup.pcommon.lang.entry.TriEntry;
import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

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
}
