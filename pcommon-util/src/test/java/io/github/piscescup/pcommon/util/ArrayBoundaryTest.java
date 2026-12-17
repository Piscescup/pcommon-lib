package io.github.piscescup.pcommon.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ArrayBoundaryTest {
    @ParameterizedTest
    @ValueSource(ints = {63, 64, 65, 127, 128, 129, 4097})
    void searchAndRemovalAgreeAcrossBitSetWordBoundaries(int size) {
        int[] input = IntStream.range(0, size)
            .map(i -> i % 64 < 2 || i % 64 >= 62 ? Integer.MIN_VALUE : i).toArray();
        var matches = new BitSet();
        for (int i = 0; i < size; i++) {
            if (input[i] == Integer.MIN_VALUE) matches.set(i);
        }
        assertEquals(matches, ArrayUtils.indexesOf(input, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE));
        assertEquals(matches.get(0, size - 1), ArrayUtils.indexesOf(input, Integer.MIN_VALUE, -1, size - 1));
        int[] remaining = Arrays.stream(input).filter(i -> i != Integer.MIN_VALUE).toArray();
        assertArrayEquals(remaining, ArrayUtils.removeAllAppearance(input, Integer.MIN_VALUE));
        assertArrayEquals(new int[0], ArrayUtils.removeElements(input, input));
    }

    @Test
    void removingManyDuplicatesMatchesRepeatedFirstRemovalIncludingNulls() {
        var random = new Random(0x5eed);
        Integer[] values = {null, Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE};
        Integer[] source = IntStream.range(0, 4097)
            .mapToObj(i -> values[random.nextInt(values.length)]).toArray(Integer[]::new);
        Integer[] targets = IntStream.range(0, 3000)
            .mapToObj(i -> i % 2 == 0 ? null : values[random.nextInt(values.length)]).toArray(Integer[]::new);
        var original = source.clone();
        var expected = new ArrayList<>(Arrays.asList(source));
        for (Integer target : targets) expected.remove(target);

        assertArrayEquals(expected.toArray(Integer[]::new), ArrayUtils.removeElements(source, targets));
        assertArrayEquals(original, source);
    }
}
