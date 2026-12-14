package io.github.piscescup.pcommon.benchmarks;

import io.github.piscescup.pcommon.stream.MoreCollectors;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/** Select the highest scores, breaking ties by encounter order. */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class TopKBenchmark {
    public record Score(int playerId, int points) {}

    private static final Comparator<Score> BY_POINTS = Comparator.comparingInt(Score::points);

    @Param({"1000", "100000"})
    public int size;

    @Param({"10", "1000"})
    public int k;

    private List<Score> scores;

    @Setup
    public void setUp() {
        Random random = new Random(42);
        scores = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            scores.add(new Score(i, random.nextInt(1000)));
        }
        // Compare player IDs as well as points to catch unstable ties at the cutoff.
        if (!jdkSortedLimit().equals(collectorTopK())) {
            throw new IllegalStateException("Top K differs from the stable descending sort");
        }
    }

    @Benchmark
    public List<Score> jdkSortedLimit() {
        return scores.stream().sorted(BY_POINTS.reversed()).limit(k).toList();
    }

    @Benchmark
    public List<Score> collectorTopK() {
        return scores.stream().collect(MoreCollectors.topK(k, BY_POINTS));
    }
}
