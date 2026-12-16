package io.github.piscescup.pcommon.lang.range;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static io.github.piscescup.pcommon.lang.range.BoundType.CLOSED;
import static io.github.piscescup.pcommon.lang.range.BoundType.OPEN;
import static org.junit.jupiter.api.Assertions.*;

class RangeTest {
    @Test
    void openBoundsRespectTheRepresentableLimitsOfEveryIntegralType() {
        checkOpenBounds(Byte.MIN_VALUE, (byte) 0, Byte.MAX_VALUE);
        checkOpenBounds(Short.MIN_VALUE, (short) 0, Short.MAX_VALUE);
        checkOpenBounds(Integer.MIN_VALUE, 0, Integer.MAX_VALUE);
        checkOpenBounds(Long.MIN_VALUE, 0L, Long.MAX_VALUE);
        checkOpenBounds(Character.MIN_VALUE, 'a', Character.MAX_VALUE);
        assertTrue(Range.lessThan(BigInteger.ZERO).contains(BigInteger.ONE.negate()));
        assertTrue(Range.greaterThan(BigInteger.ZERO).contains(BigInteger.ONE));
    }

    private static <T extends Comparable<? super T>> void checkOpenBounds(T min, T middle, T max) {
        assertTrue(Range.lessThan(min).isEmpty());
        assertTrue(Range.greaterThan(max).isEmpty());
        assertTrue(Range.greaterThan(middle).contains(max));
        assertTrue(Range.lessThan(middle).contains(min));
        var interior = Range.open(min, max);
        assertTrue(interior.contains(middle));
        assertFalse(interior.contains(min));
        assertFalse(interior.contains(max));
    }

    @Test
    void equalEndpointsRequireEqualOrderingAndBoundTypesForEquality() {
        var range = Range.closed(1, 3);
        assertNotEquals(range, range.toString());
        assertNotEquals(range, Range.closed(1, 4));
        assertNotEquals(range, Range.closedOpen(1, 3));
        assertNotEquals(range, Range.closed(1, 3, Integer::compare));
        assertEquals(range, Range.closed(1, 3, Comparator.naturalOrder()));
    }

    @ParameterizedTest
    @CsvSource({
            "CLOSED, CLOSED, true, true",
            "CLOSED, OPEN,   true, false",
            "OPEN,   CLOSED, false, true",
            "OPEN,   OPEN,   false, false"
    })
    void preservesBothBoundTypes(BoundType lower, BoundType upper, boolean includesStart, boolean includesEnd) {
        var range = Range.of(1, lower, 3, upper);
        assertTrue(range.hasLowerBound());
        assertTrue(range.hasUpperBound());
        assertEquals(1, range.getLowerEndpoint());
        assertEquals(3, range.getUpperEndpoint());
        assertSame(lower, range.getLowerBoundType());
        assertSame(upper, range.getUpperBoundType());
        assertFalse(range.contains(0));
        assertEquals(includesStart, range.contains(1));
        assertTrue(range.contains(2));
        assertEquals(includesEnd, range.contains(3));
        assertFalse(range.contains(4));
        assertFalse(range.contains(null));
    }

    @Test
    void equalEndpointsRequireTwoClosedBounds() {
        assertTrue(Range.closed(2, 2).contains(2));
        assertEquals(Range.empty(), Range.open(2, 2));
        assertEquals(Range.empty(), Range.closedOpen(2, 2));
        assertEquals(Range.empty(), Range.openClosed(2, 2));
        assertEquals(Range.empty().hashCode(), Range.open(2, 2).hashCode());
    }

    @Test
    void treatsEmptyAsAnAbsorbingElementInEitherOrder() {
        var range = Range.closed(1, 5);
        var empty = Range.open(2, 2);
        assertTrue(empty.isEmpty());
        assertFalse(empty.isAll());
        assertEquals(Range.empty(), range.intersection(empty));
        assertEquals(Range.empty(), empty.intersection(range));
        assertTrue(range.containsRange(empty));
        assertTrue(empty.containsRange(empty));
        assertFalse(empty.containsRange(range));
        assertFalse(range.overlaps(empty));
        assertFalse(empty.overlaps(range));
        assertFalse(empty.contains(2));
        assertFalse(empty.hasLowerBound());
        assertFalse(empty.hasUpperBound());
        assertThrows(IllegalStateException.class, empty::getLowerEndpoint);
        assertThrows(IllegalStateException.class, empty::getUpperBoundType);
    }

    @Test
    void intersectsWithItselfWithoutChangingValueSemantics() {
        var range = Range.closedOpen(1, 6);
        var same = range.intersection(range);
        assertEquals(range, same);
        assertEquals(range.hashCode(), same.hashCode());
        assertNotEquals(range, Range.closed(1, 6));
        assertNotEquals(range, Range.closed(1, 5));
        assertNotEquals(range, Range.empty());
    }

    @Test
    void touchingRangesShareAnEndpointOnlyWhenBothIncludeIt() {
        var left = Range.closed(1, 5);
        var right = Range.closed(5, 9);
        assertEquals(Range.closed(5, 5), left.intersection(right));
        assertTrue(left.overlaps(right));
        assertFalse(left.overlaps(Range.openClosed(5, 9)));
        assertTrue(Range.closedOpen(1, 5).intersection(right).isEmpty());
        assertTrue(left.intersection(Range.open(8, 10)).isEmpty());
    }

    @Test
    void handlesOneSidedAndUniversalRanges() {
        var low = Range.greaterThan(3);
        var high = Range.atMost(8);
        assertFalse(low.hasUpperBound());
        assertFalse(high.hasLowerBound());
        assertThrows(IllegalStateException.class, low::getUpperEndpoint);
        assertThrows(IllegalStateException.class, high::getLowerBoundType);
        assertEquals(Range.openClosed(3, 8), low.intersection(high));
        assertEquals(Range.closedOpen(3, 8), Range.atLeast(3).intersection(Range.lessThan(8)));

        Range<Integer> all = Range.all();
        assertTrue(all.isAll());
        assertTrue(all.contains(Integer.MAX_VALUE));
        assertFalse(all.contains(null));
        assertTrue(all.containsRange(low));
        assertFalse(low.containsRange(all));
        assertEquals(low, all.intersection(low));
        assertEquals(high, high.intersection(all));
        assertEquals(Range.empty(), all.intersection(Range.empty()));
        assertTrue(all.overlaps(all));
        assertNotEquals(all, Range.empty());
    }

    @Test
    void accountsForDiscreteGapsWithoutLosingTheDeclaredBounds() {
        assertTrue(Range.open(1, 2).isEmpty());
        assertTrue(Range.open((byte) 4, (byte) 5).isEmpty());
        assertTrue(Range.open((short) 0, (short) 1).isEmpty());
        assertTrue(Range.open('a', 'b').isEmpty());
        assertTrue(Range.open(Long.MAX_VALUE - 1, Long.MAX_VALUE).isEmpty());
        var large = BigInteger.ONE.shiftLeft(80);
        assertTrue(Range.open(large, large.add(BigInteger.ONE)).isEmpty());
        assertFalse(Range.greaterThan(1).overlaps(Range.lessThan(2)));
        assertTrue(Range.greaterThan(1).intersection(Range.lessThan(2)).isEmpty());
        assertTrue(Range.closed(2, 3).containsRange(Range.open(1, 4)));
        assertEquals("[2, 3]", Range.open(1, 4).intersection(Range.closed(2, 3)).toString());
        assertEquals("(1, 4)", Range.open(1, 4).toString());
        assertTrue(Range.open(1.0, 2.0).contains(1.5));
    }

    @Test
    void handlesIntegralLimitsWithoutOverflow() {
        assertTrue(Range.greaterThan(Integer.MAX_VALUE).isEmpty());
        assertTrue(Range.lessThan(Long.MIN_VALUE).isEmpty());
        assertTrue(Range.greaterThan(Byte.MAX_VALUE).isEmpty());
        assertTrue(Range.lessThan(Short.MIN_VALUE).isEmpty());
        assertTrue(Range.lessThan(Character.MIN_VALUE).isEmpty());
        assertTrue(Range.atLeast(Long.MAX_VALUE).contains(Long.MAX_VALUE));
        assertTrue(Range.atMost(Integer.MIN_VALUE).contains(Integer.MIN_VALUE));
        assertTrue(Range.closed(Integer.MIN_VALUE, Integer.MAX_VALUE).containsRange(Range.all()));
        assertFalse(Range.open(Long.MIN_VALUE, Long.MAX_VALUE).isEmpty());
    }

    @Test
    void spanCoversGapsAndChoosesTheWiderBounds() {
        var left = Range.closedOpen(1, 4);
        var right = Range.openClosed(7, 10);
        assertEquals(Range.closed(1, 10), left.span(right));
        assertEquals(Range.closed(1, 4), left.span(Range.openClosed(1, 4)));
        assertEquals(left, left.span(Range.empty()));
        assertEquals(Range.all(), Range.atMost(2).span(Range.greaterThan(7)));
        assertThrows(NullPointerException.class, () -> left.span(null));
    }

    @Test
    void supportsNonComparableEndpointsAndCustomOrderings() {
        record Ticket(int priority) {}
        Comparator<Ticket> order = Comparator.comparingInt(Ticket::priority).reversed();
        var high = new Ticket(10);
        var middle = new Ticket(5);
        var low = new Ticket(1);
        var range = Range.closed(high, low, order);
        assertTrue(range.contains(middle));
        assertFalse(range.contains(new Ticket(0)));
        assertEquals(Range.openClosed(middle, low, order), range.intersection(Range.greaterThan(middle, order)));
        assertEquals(range, range.intersection(Range.all()));
        assertEquals(range, Range.closed(high, middle, order).span(Range.closed(middle, low, order)));
        assertEquals(Range.empty(), range.intersection(Range.empty()));
        assertThrows(IllegalArgumentException.class, () -> Range.closed(low, high, order));
    }

    @Test
    void rejectsIncompatibleOrderingsForNonemptyBoundedRanges() {
        var forward = Range.closed(1, 5);
        var reverse = Range.closed(5, 1, Comparator.reverseOrder());
        assertThrows(IllegalArgumentException.class, () -> forward.intersection(reverse));
        assertThrows(IllegalArgumentException.class, () -> forward.span(reverse));
        assertThrows(IllegalArgumentException.class, () -> reverse.overlaps(forward));
        assertThrows(IllegalArgumentException.class, () -> forward.containsRange(reverse));
        var empty = Range.open(2, 2, Comparator.reverseOrder());
        assertEquals(Range.empty(), forward.intersection(empty));
        assertEquals(Range.empty(), empty.intersection(forward));
    }

    @Test
    void rejectsInvalidBoundsAndNullRanges() {
        assertThrows(IllegalArgumentException.class, () -> Range.open(3, 1));
        assertThrows(NullPointerException.class, () -> Range.closed(null, 2));
        assertThrows(NullPointerException.class, () -> Range.of(1, OPEN, 2, null));
        assertThrows(NullPointerException.class, () -> Range.lessThan(3, null));
        assertThrows(NullPointerException.class, () -> Range.empty().intersection(null));
        assertThrows(NullPointerException.class, () -> Range.all().containsRange(null));
        assertThrows(NullPointerException.class, () -> Range.empty().overlaps(null));
    }

    @Test
    void formatsFiniteInfiniteAndEmptyRanges() {
        assertEquals("∅", Range.empty().toString());
        assertEquals("(-∞, +∞)", Range.all().toString());
        assertEquals("(-∞, 2]", Range.atMost(2).toString());
        assertEquals("(0, +∞)", Range.greaterThan(0).toString());
        assertEquals("[a, z)", Range.closedOpen("a", "z").toString());
    }

    @Test
    void intervalOperationsMatchSetOperationsForAllSmallIntegerRanges() {
        // All finite endpoints lie in [-2, 2]. One sample on each side covers the infinite tails.
        List<Integer> points = List.of(-3, -2, -1, 0, 1, 2, 3);
        List<Range<Integer>> ranges = new ArrayList<>(List.of(Range.empty(), Range.all()));
        for (int start = -2; start <= 2; start++) {
            ranges.add(Range.atLeast(start));
            ranges.add(Range.greaterThan(start));
            ranges.add(Range.atMost(start));
            ranges.add(Range.lessThan(start));
            for (int end = start; end <= 2; end++) {
                ranges.add(Range.open(start, end));
                ranges.add(Range.closed(start, end));
                ranges.add(Range.closedOpen(start, end));
                ranges.add(Range.openClosed(start, end));
            }
        }

        for (var left : ranges) {
            assertEquals(points.stream().noneMatch(left::contains), left.isEmpty());
            for (var right : ranges) {
                var intersection = left.intersection(right);
                var message = left + " and " + right;
                assertEquals(right.intersection(left), intersection, message);
                var span = left.span(right);
                assertEquals(right.span(left), span, message);
                assertTrue(span.containsRange(left) && span.containsRange(right), message);
                assertEquals(points.stream().filter(right::contains).allMatch(left::contains),
                        left.containsRange(right), message);
                assertEquals(points.stream().filter(right::contains).anyMatch(left::contains),
                        left.overlaps(right), message);
                assertEquals(left.overlaps(right), !intersection.isEmpty(), message);
                for (int point : points) {
                    assertEquals(left.contains(point) && right.contains(point), intersection.contains(point), message);
                }
            }
        }
    }
}
