package io.github.piscescup.pcommon.time.measure;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

class StopwatchTest {
    private final AtomicLong ticks = new AtomicLong();
    private final Ticker ticker = ticks::get;

    @Test
    void startsAtZeroAndExcludesStoppedTimeAfterResuming() {
        var watch = new Stopwatch(ticker);
        assertFalse(watch.isRunning());
        assertEquals(Duration.ZERO, watch.elapsed());
        ticks.set(-10);
        assertSame(watch, watch.start());
        assertTrue(watch.isRunning());
        ticks.set(-3);
        assertEquals(Duration.ofNanos(7), watch.elapsed());
        ticks.set(2);
        assertSame(watch, watch.stop());
        assertFalse(watch.isRunning());
        ticks.set(100);
        assertEquals(Duration.ofNanos(12), watch.elapsed());
        watch.start();
        ticks.set(105);
        assertEquals(Duration.ofNanos(17), watch.stop().elapsed());
    }

    @Test
    void recordsLapDurationsAcrossPausesAndReturnsIndependentSnapshots() {
        var watch = Stopwatch.startNew(ticker);
        assertTrue(watch.laps().isEmpty());
        ticks.set(5);
        assertEquals(Duration.ofNanos(5), watch.lap("read"));
        var first = watch.laps();
        ticks.set(8);
        watch.stop();
        ticks.set(20);
        watch.start();
        ticks.set(24);
        assertEquals(Duration.ofNanos(7), watch.lap("read"));
        assertEquals(Duration.ZERO, watch.lap("write"));
        assertEquals(Duration.ofNanos(12), watch.elapsed());
        assertEquals(List.of(new Stopwatch.Lap("read", Duration.ofNanos(5))), first);
        assertEquals(List.of(first.getFirst(), new Stopwatch.Lap("read", Duration.ofNanos(7)),
            new Stopwatch.Lap("write", Duration.ZERO)), watch.laps());
        assertThrows(UnsupportedOperationException.class, first::clear);
    }

    @Test
    void rejectsInvalidTransitionsAndLapNamesWithoutLosingTime() {
        var watch = new Stopwatch(ticker);
        assertThrows(IllegalStateException.class, watch::stop);
        assertThrows(IllegalStateException.class, () -> watch.lap("before"));
        watch.start();
        ticks.set(3);
        assertThrows(IllegalStateException.class, watch::start);
        assertThrows(NullPointerException.class, () -> watch.lap(null));
        assertThrows(IllegalArgumentException.class, () -> watch.lap(" \t"));
        assertTrue(watch.laps().isEmpty());
        ticks.set(5);
        assertEquals(Duration.ofNanos(5), watch.lap("valid"));
        watch.stop();
        assertThrows(IllegalStateException.class, watch::stop);
        assertThrows(IllegalStateException.class, () -> watch.lap("after"));
    }

    @Test
    void rejectsInvalidLapNamesBeforeReadingTheTicker() {
        var watch = new Stopwatch(ticks::getAndIncrement);
        assertThrows(IllegalStateException.class, () -> watch.lap(null));
        watch.start();
        assertThrows(NullPointerException.class, () -> watch.lap(null));
        assertThrows(IllegalArgumentException.class, () -> watch.lap("  "));
        assertEquals(1, ticks.get());
        assertTrue(watch.laps().isEmpty());
        assertEquals(Duration.ofNanos(1), watch.lap("first"));
    }

    @Test
    void readsOnlyWhileRunningAndOnlyOnceAtEachBoundary() {
        var watch = new Stopwatch(ticks::getAndIncrement);
        watch.elapsed();
        assertEquals(0, ticks.get());
        watch.start();
        assertEquals(Duration.ofNanos(1), watch.lap("first"));
        assertEquals(Duration.ofNanos(2), watch.stop().elapsed());
        assertEquals(3, ticks.get());
    }

    @Test
    void handlesSignedTickRolloverAndLongAccumulatedDurations() {
        ticks.set(Long.MAX_VALUE - 2);
        var watch = Stopwatch.startNew(ticker);
        ticks.set(Long.MIN_VALUE + 1);
        assertEquals(Duration.ofNanos(4), watch.lap("wrapped"));
        ticks.set(0);
        assertEquals(Duration.ofNanos(Long.MAX_VALUE).plusNanos(4), watch.stop().elapsed());
    }

    @Test
    void rejectsBackwardsTicksWithoutChangingTheLastSuccessfulReading() {
        var watch = Stopwatch.startNew(ticker);
        ticks.set(5);
        assertEquals(Duration.ofNanos(5), watch.elapsed());
        ticks.set(4);
        assertThrows(IllegalStateException.class, watch::stop);
        assertTrue(watch.isRunning());
        ticks.set(7);
        assertEquals(Duration.ofNanos(7), watch.stop().elapsed());
    }

    @Test
    void measuresOneInvocationAndPreservesTheReturnedValue() {
        var value = new Object();
        var measured = Stopwatch.measure(ticker, () -> {
            ticks.addAndGet(11);
            return value;
        });
        assertSame(value, measured.value());
        assertEquals(Duration.ofNanos(11), measured.elapsed());
        assertEquals(new TimedResult<>(null, Duration.ZERO), Stopwatch.measure(ticker, () -> null));
        Duration duration = Stopwatch.measure(ticker, () -> {
            ticks.addAndGet(5);
        });
        assertEquals(Duration.ofNanos(5), duration);
        assertEquals(16, ticks.get());
    }

    @Test
    void supportsBothSystemTickerOverloadsWithoutAssumingClockResolution() {
        assertTrue(Stopwatch.startNew().isRunning());
        assertFalse(new Stopwatch().isRunning());
        TimedResult<List<String>> result = Stopwatch.measure(() -> List.of("a"));
        assertEquals(List.of("a"), result.value());
        assertFalse(result.elapsed().isNegative());
        Duration duration = Stopwatch.measure(() -> {
        });
        assertFalse(duration.isNegative());
    }

    @Test
    void propagatesFailuresWithoutMaskingThemWithASecondTick() {
        var failure = new IllegalArgumentException("failed");
        Ticker oneShot = () -> {
            if (ticks.getAndIncrement() > 0) throw new AssertionError("Unexpected second read");
            return 0;
        };
        Supplier<String> task = () -> {
            throw failure;
        };
        assertSame(failure, assertThrows(IllegalArgumentException.class, () -> Stopwatch.measure(oneShot, task)));
        Runnable action = () -> {
            throw failure;
        };
        assertSame(failure, assertThrows(IllegalArgumentException.class, () -> Stopwatch.measure(ticker, action)));
    }

    @Test
    void rejectsMissingInputsAndNegativeDurations() {
        assertThrows(NullPointerException.class, () -> Stopwatch.startNew(null));
        assertThrows(NullPointerException.class, () -> Stopwatch.measure(null, () -> "value"));
        assertThrows(NullPointerException.class, () -> Stopwatch.measure(null, () -> {
        }));
        assertThrows(NullPointerException.class, () -> Stopwatch.measure((Runnable) null));
        assertThrows(NullPointerException.class, () -> Stopwatch.measure((Supplier<?>) null));
        assertThrows(NullPointerException.class, () -> new TimedResult<>(1, null));
        assertThrows(IllegalArgumentException.class, () -> new TimedResult<>(1, Duration.ofNanos(-1)));
        assertThrows(NullPointerException.class, () -> new Stopwatch.Lap("work", null));
        assertThrows(IllegalArgumentException.class, () -> new Stopwatch.Lap("work", Duration.ofNanos(-1)));
    }
}
