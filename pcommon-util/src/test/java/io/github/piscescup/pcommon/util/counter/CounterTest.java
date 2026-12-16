package io.github.piscescup.pcommon.util.counter;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class CounterTest {
    @Test
    void resetRestoresTheConstructionValueEvenAfterSet() {
        for (Counter counter : new Counter[]{SimpleCounter.createFor("17"), AtomicCounter.createFor("17")}) {
            counter.set(-13);
            counter.decrement();
            assertEquals(-14, counter.getValue());
            counter.reset();
            assertEquals(17, counter.get());
            var number = (Number) counter;
            assertEquals(17, number.intValue());
            assertEquals(17L, number.longValue());
            assertEquals(17f, number.floatValue());
            assertEquals(17d, number.doubleValue());
        }
    }

    @Test
    void ordersByTheCurrentLongValueAndRejectsInvalidInitialValues() {
        assertTrue(SimpleCounter.create(Long.MIN_VALUE).compareTo(SimpleCounter.createFor(Long.MAX_VALUE)) < 0);
        assertTrue(AtomicCounter.createFor(Long.MAX_VALUE).compareTo(AtomicCounter.createFor(Long.MIN_VALUE)) > 0);
        assertEquals(4, SimpleCounter.createFor(4.5).get());
        assertEquals(4, AtomicCounter.createFor(4.5).get());
        assertThrows(NumberFormatException.class, () -> SimpleCounter.createFor("3.5"));
        assertThrows(NumberFormatException.class, () -> AtomicCounter.createFor("9223372036854775808"));
    }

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
        assertEquals("100000", counter.toString());
    }

    @Test
    void wrapsAroundAtBothLongBoundariesForEveryImplementation() {
        for (Counter counter : new Counter[]{Counter.simple(), Counter.atomic()}) {
            counter.set(Long.MIN_VALUE);
            assertEquals(Long.MAX_VALUE, counter.subtractAndGet(1));
            assertEquals(Long.MIN_VALUE, counter.incrementAndGet());
            assertEquals(Long.MAX_VALUE, counter.decrementAndGet());
            assertEquals(Long.MIN_VALUE, counter.addAndGet(1));
            assertEquals(0, counter.subtractAndGet(Long.MIN_VALUE));
            assertEquals(Long.MIN_VALUE, counter.subtractAndGet(Long.MIN_VALUE));
            counter.set(Long.MAX_VALUE);
            assertEquals(Long.MIN_VALUE, counter.subtractAndGet(-1));
        }
    }
}
