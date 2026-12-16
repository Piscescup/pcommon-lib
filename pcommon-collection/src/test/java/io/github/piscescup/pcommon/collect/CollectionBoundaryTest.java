package io.github.piscescup.pcommon.collect;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.AbstractList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class CollectionBoundaryTest {
    private record Key(int value) {
        @Override
        public int hashCode() {
            return 0;
        }
    }

    @Test
    void identicalHashesPreserveFirstEncounterOrderAndIndependentCounts() {
        int distinct = 97;
        var input = IntStream.range(0, distinct * 32 + 1).boxed().toList();
        var keys = input.stream().map(i -> new Key(i % distinct)).toList();
        var first = input.subList(0, distinct);
        var last = MapUtils.indexBy(input, keys::get, (previous, next) -> next);
        var counts = CollectionUtils.frequencyMap(keys);

        assertEquals(first, ListUtils.distinctBy(input, keys::get));
        assertEquals(keys.subList(0, distinct), List.copyOf(last.keySet()));
        assertEquals(List.copyOf(last.keySet()), List.copyOf(counts.keySet()));
        for (int i : first) {
            assertEquals(i == 0 ? 33L : 32L, counts.get(new Key(i)));
            assertEquals(i == 0 ? distinct * 32 : distinct * 31 + i, last.get(new Key(i)));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, Integer.MIN_VALUE + 1, Integer.MAX_VALUE})
    void rotatesWithoutOverflowWhenTheDistanceCannotBeNegatedSafely(int distance) {
        var input = IntStream.range(0, 257).boxed().toList();
        var rotated = ListUtils.rotate(input, distance);
        assertEquals(input.size(), rotated.size());
        for (int i = 0; i < input.size(); i++) {
            assertEquals(Math.floorMod((long) i - distance, input.size()), rotated.get(i));
        }
    }

    @Test
    void strictZipRejectsAMaximalSizeMismatchBeforeReadingEitherSide() {
        var huge = new AbstractList<Integer>() {
            @Override
            public Integer get(int index) {
                return fail("Size mismatch must be detected before reading elements");
            }

            @Override
            public int size() {
                return Integer.MAX_VALUE;
            }
        };
        assertThrows(IllegalArgumentException.class, () -> ListUtils.zipStrict(huge, List.of(1)));
        assertThrows(IllegalArgumentException.class, () -> ListUtils.zipStrict(List.of(1), huge));
    }
}
