package io.github.piscescup.pcommon.function;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class FunctionBoundaryTest {
    private record Key(int id) {
        @Override
        public int hashCode() {
            return 0;
        }
    }

    @Test
    void concurrentMemoizationRetriesEachCollidingPairAfterItsFirstFailure() {
        var attempts = new AtomicIntegerArray(64);
        var failures = new AtomicInteger();
        var firstAttempt = new IllegalStateException("try again");
        BinFunction<Key, Key, Key> compute = (a, b) -> {
            int index = a.id() * 8 + b.id();
            if (attempts.getAndIncrement(index) == 0) throw firstAttempt;
            return new Key(index);
        };
        var cached = compute.memorized();
        var results = IntStream.range(0, 2048).parallel().mapToObj(i -> {
            var left = new Key(i / 8 % 8);
            var right = new Key(i % 8);
            try {
                return cached.apply(left, right);
            } catch (IllegalStateException failure) {
                assertSame(firstAttempt, failure);
                failures.incrementAndGet();
                return cached.apply(left, right);
            }
        }).toList();

        assertEquals(64, failures.get());
        for (int i = 0; i < attempts.length(); i++) {
            assertEquals(2, attempts.get(i));
            assertEquals(new Key(i), results.get(i));
        }
        for (int i = 64; i < results.size(); i++) {
            assertSame(results.get(i % 64), results.get(i));
        }
    }

    @Test
    void aLongScheduleUsesItsSnapshotAndStopsAtTheFirstException() {
        var calls = new AtomicInteger();
        QuinConsumer<Integer, Integer, Integer, Integer, Integer> step =
            (a, b, c, d, e) -> calls.addAndGet(a + b + c + d + e);
        var steps = new ArrayList<>(Collections.nCopies(32_768, step));
        var failure = new IllegalArgumentException("stop");
        steps.add((a, b, c, d, e) -> {
            throw failure;
        });
        steps.add((a, b, c, d, e) -> fail("A step ran after the failure"));
        var schedule = QuinConsumer.schedule(steps);
        steps.clear();

        assertSame(failure, assertThrows(IllegalArgumentException.class,
            () -> schedule.accept(1, 2, 3, 4, 5)));
        assertEquals(32_768 * 15, calls.get());
    }
}
