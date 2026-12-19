package io.github.piscescup.pcommon.stream;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static io.github.piscescup.pcommon.stream.MoreCollectors.*;
import static org.junit.jupiter.api.Assertions.*;

class OrderedCollectorsTest {
    @Test
    void orderedMapsKeepNullKeysNullResultsAndFirstOccurrenceOrder() {
        var map = Stream.of("z", null, "a").parallel().collect(toMapOrdered(Function.identity(), _ -> (String) null));
        assertEquals(Arrays.asList("z", null, "a"), new ArrayList<>(map.keySet()));
        assertTrue(map.containsKey(null));
        assertNull(map.get("z"));
        assertThrows(UnsupportedOperationException.class, () -> map.put("x", "x"));
        assertThrows(UnsupportedOperationException.class, () -> map.entrySet().iterator().next().setValue("x"));
        assertThrows(IllegalStateException.class,
            () -> Stream.of(1, 1).collect(toMapOrdered(Function.identity(), _ -> null)));
        assertThrows(IllegalStateException.class,
            () -> Stream.of(1, 2, 1).parallel().collect(toMapOrdered(Function.identity(), _ -> null)));
        var merged = Stream.of("z", "a", "z", "b", "a").parallel().collect(
            toMapOrdered(Function.identity(), word -> word.equals("z") ? null : word, (a, b) -> a == null ? null : a + b));
        assertEquals(List.of("z", "a", "b"), List.copyOf(merged.keySet()));
        assertNull(merged.get("z"));
        assertEquals("aa", merged.get("a"));
        var collector = toMapOrdered((Integer n) -> n % 5, Object::toString, (a, b) -> a + "," + b);
        var input = IntStream.range(0, 300).boxed().toList();
        assertEquals(input.stream().collect(collector), input.parallelStream().collect(collector));
        assertThrows(NullPointerException.class, () -> toMapOrdered(Function.identity(), Function.identity(), null));
    }

    @Test
    void setMultimapDeduplicatesInEncounterOrderAtBothLevels() {
        var grouped = Stream.of("b3", "a2", "b1", "b3", "b2", "a1", null, null).parallel().collect(
            toSetMultimap(value -> value == null ? null : value.charAt(0),
                value -> value == null ? null : value.charAt(1)));
        assertEquals(Arrays.asList('b', 'a', null), new ArrayList<>(grouped.keySet()));
        assertEquals(List.of('3', '1', '2'), List.copyOf(grouped.get('b')));
        assertEquals(Collections.singleton(null), grouped.get(null));
        assertThrows(UnsupportedOperationException.class, grouped::clear);
        assertThrows(UnsupportedOperationException.class, grouped.get('b')::clear);
        assertEquals(Map.of(1, Set.of("a", "b")), Stream.of("a", "b", "b").collect(toSetMultimap(String::length)));
        assertThrows(NullPointerException.class, () -> toSetMultimap(null));
        assertThrows(NullPointerException.class, () -> toSetMultimap(Function.identity(), null));
    }

    @Test
    void computesExactTotalsAndRoundsOnlyWhenRequestingTheAverage() {
        var collector = summarizingBigDecimal((String text) -> new BigDecimal(text));
        var input = List.of("10000000000000000000000000000000000000001.00", "-9", "-9.000", "12");
        var summary = input.parallelStream().collect(collector);
        assertEquals(input.stream().collect(collector), summary);
        assertEquals(4, summary.count());
        assertEquals(new BigDecimal("9999999999999999999999999999999999999995.000"), summary.sum());
        assertEquals(new BigDecimal("-9"), summary.min().orElseThrow());
        assertEquals(new BigDecimal(input.getFirst()), summary.max().orElseThrow());
        assertEquals(summary.sum().divide(BigDecimal.valueOf(4)), summary.average().orElseThrow());
        var repeating = Stream.of("0", "1", "0").collect(collector);
        assertEquals(BigDecimal.ONE.divide(BigDecimal.valueOf(3), MathContext.DECIMAL128),
            repeating.average().orElseThrow());
        assertEquals(new BigDecimal("0.34"), repeating.average(2, RoundingMode.UP).orElseThrow());
        assertThrows(ArithmeticException.class, () -> repeating.average(MathContext.UNLIMITED));
        var empty = Stream.of("1", "2", "3").parallel().filter(_ -> false).collect(collector);
        assertEquals(0, empty.count());
        assertEquals(BigDecimal.ZERO, empty.sum());
        assertTrue(empty.min().isEmpty());
        assertTrue(empty.max().isEmpty());
        assertTrue(empty.average().isEmpty());
        assertTrue(empty.average(2, RoundingMode.DOWN).isEmpty());
        assertThrows(NullPointerException.class, () -> summarizingBigDecimal(null));
        assertThrows(NullPointerException.class, () -> Stream.of("x").collect(summarizingBigDecimal(_ -> null)));
    }

    @Test
    void rejectsInconsistentSummaryMetadata() {
        var zero = Optional.of(BigDecimal.ZERO);
        var one = Optional.of(BigDecimal.ONE);
        var empty = Optional.<BigDecimal>empty();
        assertThrows(IllegalArgumentException.class, () -> new BigDecimalSummary(-1, BigDecimal.ZERO, empty, empty));
        assertThrows(IllegalArgumentException.class, () -> new BigDecimalSummary(1, BigDecimal.ZERO, empty, empty));
        assertThrows(IllegalArgumentException.class, () -> new BigDecimalSummary(1, BigDecimal.ZERO, one, empty));
        assertThrows(IllegalArgumentException.class, () -> new BigDecimalSummary(0, BigDecimal.ONE, empty, empty));
        assertThrows(IllegalArgumentException.class, () -> new BigDecimalSummary(1, BigDecimal.ONE, one, zero));
    }
}
