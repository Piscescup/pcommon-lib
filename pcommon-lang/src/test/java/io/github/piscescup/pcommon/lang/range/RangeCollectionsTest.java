package io.github.piscescup.pcommon.lang.range;

import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RangeCollectionsTest {
    @Test
    void mergesOnlyConnectedIntervalsAndReturnsIndependentSnapshots() {
        var source = new ArrayList<>(List.of(Range.closedOpen(5, 8), Range.closedOpen(1, 5),
            Range.closed(2, 4), Range.<Integer>empty(), Range.closed(9, 10)));
        var set = RangeSet.copyOf(source);
        source.clear();
        assertEquals(List.of(Range.closedOpen(1, 8), Range.closed(9, 10)), set.asRanges());
        assertFalse(set.contains(null));
        assertTrue(set.contains(9));
        assertFalse(set.contains(8));
        assertFalse(set.contains(0));
        assertFalse(set.contains(11));
        assertTrue(set.encloses(Range.open(0, 8)));
        assertTrue(set.encloses(Range.closed(9, 10)));
        assertFalse(set.encloses(Range.atLeast(11)));
        assertFalse(set.encloses(Range.closed(6, 9)));
        assertEquals(Range.closed(1, 10), set.span());
        assertThrows(UnsupportedOperationException.class, () -> set.asRanges().clear());
        assertEquals(set, RangeSet.copyOf(set.asRanges()));
        assertEquals(set.asRanges().hashCode(), set.hashCode());
        assertEquals(set.asRanges().toString(), set.toString());
        assertNotEquals(set, source);
        assertNotEquals(set, RangeSet.of(Range.closed(1, 10)));
    }

    @Test
    void discreteLimitsAndOpenHolesPreservePointSemantics() {
        assertEquals(List.of(Range.closed(1, 3)), RangeSet.of(Range.closed(1, 2), Range.closed(3, 3)).asRanges());
        assertEquals(List.of(Range.closed(BigInteger.ZERO, BigInteger.ONE)), RangeSet.of(
            Range.closed(BigInteger.ZERO, BigInteger.ZERO), Range.closed(BigInteger.ONE, BigInteger.ONE)).asRanges());
        var hole = RangeSet.of(Range.lessThan(5), Range.greaterThan(5));
        assertFalse(hole.contains(5));
        assertEquals(RangeSet.of(Range.closed(5, 5)), hole.complement(Range.all()));
        assertEquals(RangeSet.of(Range.all()), hole.union(RangeSet.of(Range.closed(5, 5))));
        assertEquals(RangeSet.of(Range.all()), RangeSet.of(Range.<Integer>all(), Range.lessThan(5)));
        var wholeDomain = RangeSet.of(Range.closed(Long.MIN_VALUE, Long.MAX_VALUE));
        assertTrue(wholeDomain.complement(Range.all()).isEmpty());
        assertTrue(wholeDomain.encloses(Range.all()));
        var empty = RangeSet.<Integer>of();
        assertTrue(empty.span().isEmpty());
        assertTrue(empty.encloses(Range.empty()));
        assertFalse(empty.encloses(Range.all()));
        assertEquals(empty, hole.intersection(empty));
        assertSame(hole, hole.difference(empty));
        assertSame(empty, empty.difference(hole));
        assertEquals(hole, RangeSet.<Integer>of(Range.all()).intersection(hole));
    }

    @Test
    void preservesCustomOrderingAndRejectsMixedOrdersEvenAfterAUniversalRange() {
        var reverse = Comparator.<Integer>reverseOrder();
        var high = Range.closed(5, 3, reverse);
        var low = Range.closed(2, 1, reverse);
        var custom = RangeSet.of(low, high);
        assertEquals(List.of(high, low), custom.asRanges());
        assertEquals(List.of(Range.open(3, 2, reverse)), custom.complement(Range.closed(5, 1, reverse)).asRanges());
        assertEquals(custom, RangeSet.<Integer>of(Range.all()).intersection(custom));
        var ascending = RangeSet.of(Range.closed(0, 1));
        assertThrows(IllegalArgumentException.class, () -> custom.union(ascending));
        assertThrows(IllegalArgumentException.class, () -> custom.intersection(ascending));
        assertThrows(IllegalArgumentException.class, () -> custom.difference(ascending));
        assertThrows(IllegalArgumentException.class, () -> custom.encloses(Range.atLeast(2)));
        assertThrows(IllegalArgumentException.class, () -> RangeSet.of(Range.all(), high, Range.atLeast(2)));
        assertThrows(NullPointerException.class, () -> RangeSet.of(high, null));
        assertThrows(NullPointerException.class, () -> custom.intersection(null));
        assertThrows(NullPointerException.class, () -> custom.difference(null));
    }

    @Test
    void comparesAlgebraWithPointwiseMembershipForRandomOpenAndClosedEndpoints() {
        var random = new Random(2468);
        for (int trial = 0; trial < 300; trial++) {
            var left = randomSet(random);
            var right = randomSet(random);
            var union = left.union(right);
            var shared = left.intersection(right);
            var difference = left.difference(right);
            var gaps = left.complement(Range.closed(-4, 4));
            for (int i = -12; i <= 12; i++) {
                assertEquals(left.contains(i) || right.contains(i), union.contains(i));
                assertEquals(left.contains(i) && right.contains(i), shared.contains(i));
                assertEquals(left.contains(i) && !right.contains(i), difference.contains(i));
                assertEquals(i >= -4 && i <= 4 && !left.contains(i), gaps.contains(i));
                assertEquals(left.contains(i), left.encloses(Range.closed(i, i)));
            }
        }
    }

    private RangeSet<Integer> randomSet(Random random) {
        var ranges = new ArrayList<Range<Integer>>();
        int n = random.nextInt(8);
        for (int i = 0; i < n; i++) {
            int start = random.nextInt(-9, 10);
            int end = start + random.nextInt(6);
            ranges.add(switch (random.nextInt(6)) {
                case 0 -> Range.lessThan(end);
                case 1 -> Range.greaterThan(start);
                case 2 -> Range.closedOpen(start, end);
                case 3 -> Range.open(start, end);
                case 4 -> Range.openClosed(start, end);
                default -> Range.closed(start, end);
            });
        }
        return RangeSet.copyOf(ranges);
    }

    @Test
    void pointLookupAndClippingKeepBoundariesAndEncounterOrder() {
        var builder = RangeMap.<Integer, String>builder().put(Range.atLeast(5), "upper");
        var first = builder.build();
        var map = builder.put(Range.lessThan(5), "lower").build();
        assertNull(first.get(4));
        assertNull(map.get(null));
        assertNull(first.getEntry(4));
        assertEquals("lower", map.get(4));
        assertEquals(Map.entry(Range.atLeast(5), "upper"), map.getEntry(5));
        var clipped = map.subRangeMap(Range.closed(3, 7));
        assertEquals(List.of(Range.closedOpen(3, 5), Range.closed(5, 7)),
            List.copyOf(clipped.asMapOfRanges().keySet()));
        assertEquals(first, map.subRangeMap(Range.atLeast(5)));
        assertEquals(map, RangeMap.copyOf(map.asMapOfRanges()));
        assertEquals(map.asMapOfRanges().hashCode(), map.hashCode());
        assertEquals(map.asMapOfRanges().toString(), map.toString());
        assertNotEquals(map, first);
        assertNotEquals(map, builder);
        assertThrows(UnsupportedOperationException.class, () -> map.getEntry(5).setValue("x"));
        assertThrows(UnsupportedOperationException.class, () -> map.asMapOfRanges().clear());
        assertTrue(map.subRangeMap(Range.empty()).asMapOfRanges().isEmpty());
        assertEquals("all", RangeMap.<Integer, String>builder().put(Range.all(), "all").build().get(1));
    }

    @Test
    void aUniversalRangeCannotHideIncompatibleOrderings() {
        var builder = RangeMap.<Integer, String>builder().put(Range.all(), "all");
        var reversed = Range.atLeast(1, Comparator.reverseOrder());
        assertThrows(NullPointerException.class, () -> builder.put(reversed, null));
        builder.put(Range.atLeast(1), "ordered");
        assertThrows(IllegalArgumentException.class, () -> builder.put(reversed, "incompatible"));
        assertThrows(IllegalArgumentException.class, builder::build);
    }

    @Test
    void rejectsInvalidRangeMappings() {
        var builder = RangeMap.<Integer, String>builder();
        assertThrows(IllegalArgumentException.class, () -> builder.put(Range.empty(), "x"));
        assertThrows(NullPointerException.class, () -> builder.put(Range.all(), null));
        assertThrows(NullPointerException.class, () -> builder.build().subRangeMap(null));
        builder.put(Range.closed(1, 4), "a");
        assertThrows(IllegalArgumentException.class, () -> builder.put(Range.atLeast(1, Comparator.reverseOrder()), "x"));
        assertThrows(IllegalArgumentException.class, () -> builder.put(Range.atLeast(4), "b").build());
        assertThrows(IllegalArgumentException.class, () -> RangeMap.<Integer, String>builder()
            .put(Range.all(), "all").put(Range.atLeast(1), "more").build());
        assertThrows(IllegalArgumentException.class, () -> RangeMap.<Integer, String>builder()
            .put(Range.atLeast(1), "one").put(Range.atLeast(1), "two").build());
    }
}
