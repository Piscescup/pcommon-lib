package io.github.piscescup.pcommon.benchmarks;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

/** Check the benchmark workloads against their JDK references without timing the machine. */
class BenchmarkInputsTest {
    @ParameterizedTest
    @CsvSource({"0, 0", "1, 0", "1, 1", "10000, 37", "4096, 2147483647"})
    void rankingKeepsStableTiesAndCapsResultsAtInputSize(int size, int limit) {
        var benchmark = new TopKBenchmark();
        benchmark.size = size;
        benchmark.k = limit;
        benchmark.setUp();
        var result = benchmark.collectorTopK();
        assertEquals(Math.min(size, limit), result.size());
        assertEquals(benchmark.jdkSortedLimit(), result);
        for (int i = 1; i < result.size(); i++) {
            var previous = result.get(i - 1);
            var current = result.get(i);
            assertTrue(previous.points() > current.points()
                || previous.points() == current.points() && previous.playerId() < current.playerId());
        }
    }

    @ParameterizedTest
    @CsvSource({"1, 1, 1", "99, 1, 1", "10001, 1, 100", "4096, 100, 4096"})
    void duplicateHeavyAndAllUniqueRunsAgreeOnTheFirstEvent(int size, int percent, int expectedUsers) {
        var benchmark = new DistinctByBenchmark();
        benchmark.size = size;
        benchmark.distinctPercent = percent;
        benchmark.setUp();
        var expected = benchmark.jdkLinkedHashMap();
        assertEquals(expectedUsers, expected.size());
        assertEquals(expected, benchmark.listDistinctBy());
        assertEquals(expected, benchmark.gatherDistinctBy());
        assertEquals(expectedUsers, expected.stream().map(DistinctByBenchmark.Event::userId).distinct().count());
    }

    @ParameterizedTest
    @CsvSource({"0, 10", "-2147483648, 100", "1, 0", "1, 101", "1, 2147483647"})
    void invalidDistributionsAreRejectedBeforeGeneratingEvents(int size, int percent) {
        var benchmark = new DistinctByBenchmark();
        benchmark.size = size;
        benchmark.distinctPercent = percent;
        assertThrows(IllegalArgumentException.class, benchmark::setUp);
    }
}
