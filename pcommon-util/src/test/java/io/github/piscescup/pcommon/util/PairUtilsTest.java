package io.github.piscescup.pcommon.util;

import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PairUtilsTest {
    @Test
    void mapsEachSideIndependentlyOrTogether() {
        var pair = Pair.of("key", 4);
        assertEquals(Pair.of(3, 4), PairUtils.mappedLeftOrThrow(pair, String::length));
        assertEquals(Pair.of("key", "4"), PairUtils.mappedRightOrThrow(pair, Object::toString));
        assertEquals(Pair.of(3, "4"), PairUtils.mappedOrThrow(pair, String::length, Object::toString));
        assertEquals("key", PairUtils.applyLeftOrThrow(pair, String::trim));
        assertEquals("4", PairUtils.applyRightOrThrow(pair, Object::toString));
        assertEquals("key=4", PairUtils.applyOrThrow(pair, (k, v) -> k + "=" + v));
    }

    @Test
    void passesNullElementsToTheConsumer() {
        Pair<String, Integer> pair = Pair.of("key", null);
        Map<String, Integer> result = new HashMap<>();
        PairUtils.acceptOrThrow(pair, result::put);
        assertTrue(result.containsKey("key"));
        assertNull(result.get("key"));
    }

    @Test
    void propagatesCheckedExceptionsWithoutWrappingOrRunningTheNextMapper() {
        var pair = Pair.of("key", 4);
        var failure = new IOException("failed");
        FailableFunction<String, String, IOException> read = key -> {
            throw failure;
        };
        assertSame(failure, assertThrows(IOException.class, () ->
            PairUtils.mappedOrThrow(pair, read, value -> fail("right mapper ran"))));
        assertSame(failure, assertThrows(IOException.class, () ->
            PairUtils.applyOrThrow(pair, (key, value) -> {
                throw failure;
            })));
        assertSame(failure, assertThrows(IOException.class, () ->
            PairUtils.acceptOrThrow(pair, (key, value) -> {
                throw failure;
            })));
    }

    @Test
    void validatesBothMappersBeforeRunningEither() {
        assertThrows(NullPointerException.class, () ->
            PairUtils.mappedOrThrow(Pair.of("a", "b"), left -> fail("left mapper ran"), null));
    }
}
