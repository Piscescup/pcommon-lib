package io.github.piscescup.pcommon.lang.compare;

import org.junit.jupiter.api.Test;

import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

class ObjectComparisonTest {
    @Test
    void nullsAndIdenticalReferencesAreOrderedWithoutCallingTheComparator() {
        Comparator<Object> unexpected = (a, b) -> fail("unexpected comparison");
        var value = new Object();
        assertEquals(0, ObjectComparison.compare(value, value, unexpected));
        assertEquals(0, ObjectComparison.compare(null, null, unexpected));
        assertTrue(ObjectComparison.compare(null, value, unexpected) < 0);
        assertTrue(ObjectComparison.compare(value, null, unexpected) > 0);
    }

    @Test
    void aCustomComparatorCanOrderObjectsWithoutNaturalOrdering() {
        record Item(int rank) {
        }
        var low = new Item(1);
        var high = new Item(2);
        assertTrue(ObjectComparison.compare(low, high, Comparator.comparingInt(Item::rank)) < 0);
        assertThrows(IllegalArgumentException.class, () -> ObjectComparison.compare(low, high));
        assertThrows(IllegalArgumentException.class, () -> ObjectComparison.compare(1, high));
    }

    @Test
    void incompatibleNaturalOrderingsReportBothTypesAndPreserveTheCause() {
        var error = assertThrows(ClassCastException.class, () -> ObjectComparison.compare("1", 1));
        assertInstanceOf(ClassCastException.class, error.getCause());
        assertTrue(error.getMessage().contains(String.class.getName()));
        assertTrue(error.getMessage().contains(Integer.class.getName()));
    }
}
