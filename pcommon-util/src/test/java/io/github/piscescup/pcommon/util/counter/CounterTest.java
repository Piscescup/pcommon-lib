package io.github.piscescup.pcommon.util.counter;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class CounterTest {
    @Test
    void simpleCounterSupportsSequentialUpdatesAndReset() {
        Counter counter = Counter.simple();
        assertInstanceOf(SimpleCounter.class, counter);
        counter.increment();
        assertEquals(4, counter.addAndGet(3));
        assertEquals(3, counter.decrementAndGet());
        counter.reset();
        assertEquals(0, counter.get());
    }

    @Test
    void atomicCounterKeepsAllParallelUpdates() {
        Counter counter = Counter.atomic();
        assertInstanceOf(AtomicCounter.class, counter);
        IntStream.range(0, 100_000).parallel().forEach(i -> counter.increment());
        assertEquals(100_000, counter.get());
    }
}
