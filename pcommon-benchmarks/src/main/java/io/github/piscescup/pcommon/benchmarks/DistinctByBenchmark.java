package io.github.piscescup.pcommon.benchmarks;

import io.github.piscescup.pcommon.collect.ListUtils;
import io.github.piscescup.pcommon.stream.MoreGatherers;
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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/** Keep the first event for each user, in encounter order. */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(2)
public class DistinctByBenchmark {
    public record Event(int id, Integer userId) {}

    @Param({"1000", "100000"})
    public int size;

    @Param({"10", "100"})
    public int distinctPercent;

    private List<Event> events;

    @Setup
    public void setUp() {
        if (size < 1 || distinctPercent < 1 || distinctPercent > 100) {
            throw new IllegalArgumentException("Expected size > 0 and 1 <= distinctPercent <= 100");
        }
        int users = Math.max(1, (int) ((long) size * distinctPercent / 100));
        events = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            events.add(new Event(i, i % users));
        }
        Collections.shuffle(events, new Random(42));

        List<Event> expected = jdkLinkedHashMap();
        if (!expected.equals(listDistinctBy()) || !expected.equals(gatherDistinctBy())) {
            throw new IllegalStateException("Distinct events differ from the first events in encounter order");
        }
    }

    @Benchmark
    public List<Event> jdkLinkedHashMap() {
        var first = new LinkedHashMap<Integer, Event>();
        for (Event event : events) {
            first.putIfAbsent(event.userId(), event);
        }
        return List.copyOf(first.values());
    }

    @Benchmark
    public List<Event> listDistinctBy() {
        return ListUtils.distinctBy(events, Event::userId);
    }

    @Benchmark
    public List<Event> gatherDistinctBy() {
        return events.stream().gather(MoreGatherers.distinctBy(Event::userId)).toList();
    }
}
