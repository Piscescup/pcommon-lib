package io.github.piscescup.pcommon.util;

import io.github.piscescup.pcommon.contract.IntBuilder;
import io.github.piscescup.pcommon.lang.pair.Pair;
import org.junit.jupiter.api.Test;

import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

class CompareUtilsTest {
    @Test
    void builderAndPairUseTheSameOrdering() {
        Pair<String, Integer> left = Pair.of("a", null);
        Pair<String, Integer> right = Pair.of("a", 1);
        IntBuilder builder = CompareUtils.createCompareBuilder()
            .compare(left.getLeft(), right.getLeft())
            .tryCompare(left.getRight(), right.getRight());
        assertEquals(left.compareTo(right), builder.buildAsInt());
        assertEquals(-1, builder.boxed().build());
    }

    @Test
    void respectsCustomOrderingAndStopsOnTheFirstDifference() {
        int result = CompareUtils.createCompareBuilder()
            .tryCompare(1, 2, Comparator.reverseOrder())
            .tryCompare(new Object(), new Object())
            .executeCompare();
        assertTrue(result > 0);
    }

    @Test
    void rejectsMissingAndIncompatibleNaturalOrderings() {
        var builder = CompareUtils.createCompareBuilder();
        assertThrows(IllegalArgumentException.class, () -> builder.tryCompare(new Object(), new Object()));
        assertThrows(ClassCastException.class, () -> builder.tryCompare("x", 1));
    }
}
