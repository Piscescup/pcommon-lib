package io.github.piscescup.pcommon.stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Comparator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class StreamBoundaryTest {
    private record Row(int id, int score) {}

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 31, 257, 4096, Integer.MAX_VALUE})
    void parallelRankingMatchesStableSortAcrossLargeGroupsOfTies(int k) {
        int[] scores = {Integer.MAX_VALUE, 0, Integer.MIN_VALUE, -1, 0, 1, Integer.MIN_VALUE};
        var rows = IntStream.range(0, 4097).mapToObj(i -> new Row(i, scores[i % scores.length])).toList();
        var byScore = Comparator.comparingInt(Row::score);

        assertEquals(rows.stream().sorted(byScore.reversed()).limit(k).toList(),
                rows.parallelStream().collect(MoreCollectors.topK(k, byScore)));
        assertEquals(rows.stream().sorted(byScore).limit(k).toList(),
                rows.parallelStream().collect(MoreCollectors.bottomK(k, byScore)));
    }

    @Test
    void firstLargeChunkConsumesOnlyOneElementOfTheNextGroup() {
        int size = 65_536;
        var inspected = new AtomicInteger();
        var chunk = IntStream.range(0, Integer.MAX_VALUE).boxed()
                .gather(MoreGatherers.chunkBy(i -> {
                    if (inspected.incrementAndGet() > size + 1) fail("Read beyond the next group boundary");
                    return i / size;
                }))
                .findFirst().orElseThrow();

        assertEquals(size + 1, inspected.get());
        assertEquals(IntStream.range(0, size).boxed().toList(), chunk);
        assertThrows(UnsupportedOperationException.class, () -> chunk.add(1));
    }
}
