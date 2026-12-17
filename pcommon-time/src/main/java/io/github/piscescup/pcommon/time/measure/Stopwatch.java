package io.github.piscescup.pcommon.time.measure;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static io.github.piscescup.pcommon.lang.validation.ArgumentValidation.requiresTrue;
import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;
import static io.github.piscescup.pcommon.lang.validation.StateValidation.checkState;

/**
 * Measures time spent running. Starting a stopped stopwatch resumes it.
 * Stopped intervals contribute to neither elapsed time nor lap durations.
 * Each stopwatch is intended for use by one thread at a time.
 *
 * <pre>{@code
 * var watch = Stopwatch.startNew();
 * var lines = Files.readAllLines(path);
 * watch.lap("read");
 * var sorted = lines.stream().sorted().toList();
 * watch.lap("sort");
 * Duration total = watch.stop().elapsed();
 * }</pre>
 *
 * <p>For a single operation, use {@link #measure(Supplier)} or {@link #measure(Runnable)}.
 * An injected ticker makes measurements deterministic in tests.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Stopwatch {
    private final Ticker ticker;
    private final List<Lap> laps = new ArrayList<>();
    private boolean running;
    private long lastTick;
    private Duration elapsed = Duration.ZERO;
    private Duration lastLapAt = Duration.ZERO;

    /**
     * A named interval of running time between consecutive lap boundaries.
     *
     * @param name    the lap label
     * @param elapsed the duration of this lap alone
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public record Lap(String name, Duration elapsed) {
        /**
         * Creates a lap with a non-blank name and a non-negative duration.
         *
         * @param name    the lap label
         * @param elapsed the duration of this lap alone
         * @throws NullPointerException     if either argument is null
         * @throws IllegalArgumentException if name is blank or elapsed is negative
         */
        public Lap {
            checkLapName(name);
            requireNonNull(elapsed, "elapsed");
            requiresTrue(!elapsed.isNegative(), "Lap duration must be non-negative");
        }
    }

    private static void checkLapName(String name) {
        requireNonNull(name, "name");
        requiresTrue(!name.isBlank(), "Lap name must not be blank");
    }

    /**
     * Creates a stopped stopwatch at zero using the system ticker.
     */
    public Stopwatch() {
        this(Ticker.system());
    }

    /**
     * Creates a stopped stopwatch at zero. The first read occurs on start.
     *
     * @param ticker the nanosecond source
     * @throws NullPointerException if ticker is null
     */
    public Stopwatch(Ticker ticker) {
        this.ticker = requireNonNull(ticker, "ticker");
    }

    /**
     * Starts a new stopwatch using the system ticker.
     *
     * @return the running stopwatch
     */
    public static Stopwatch startNew() {
        return new Stopwatch().start();
    }

    /**
     * Starts a new stopwatch using the supplied ticker.
     *
     * @param ticker the nanosecond source
     * @return the running stopwatch
     * @throws NullPointerException if ticker is null
     */
    public static Stopwatch startNew(Ticker ticker) {
        return new Stopwatch(ticker).start();
    }

    /**
     * Starts or resumes timing, retaining elapsed time and all recorded laps.
     *
     * @return this stopwatch
     * @throws IllegalStateException if already running
     */
    public Stopwatch start() {
        checkState(!running, "Stopwatch is already running");
        lastTick = ticker.read();
        running = true;
        return this;
    }

    /**
     * Pauses timing. Any unfinished lap continues on the next start.
     *
     * @return this stopwatch
     * @throws IllegalStateException if stopped or the ticker moved backwards
     */
    public Stopwatch stop() {
        checkState(running, "Stopwatch is stopped");
        elapsed();
        running = false;
        return this;
    }

    /**
     * Checks whether time is currently accumulating.
     *
     * @return true while running
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Gets the total running time, including any unfinished lap.
     *
     * @return the elapsed duration, zero before the first start
     * @throws IllegalStateException if the ticker moved backwards
     */
    public Duration elapsed() {
        if (running) {
            long now = ticker.read();
            elapsed = elapsed.plusNanos(nanosBetween(lastTick, now));
            lastTick = now;
        }
        return elapsed;
    }

    /**
     * Records the running time since the previous lap or, for the first lap,
     * since the first start. Names may repeat. Invalid names are rejected
     * before the ticker is read.
     *
     * @param name a non-blank label
     * @return the duration of this lap alone
     * @throws IllegalStateException    if stopped or the ticker moved backwards
     * @throws NullPointerException     if name is null
     * @throws IllegalArgumentException if name is blank
     */
    public Duration lap(String name) {
        checkState(running, "Stopwatch is stopped");
        checkLapName(name);
        Duration now = elapsed();
        var lap = new Lap(name, now.minus(lastLapAt));
        laps.add(lap);
        lastLapAt = now;
        return lap.elapsed();
    }

    /**
     * Gets a snapshot of all completed laps in recording order.
     *
     * @return an unmodifiable list of laps
     */
    public List<Lap> laps() {
        return List.copyOf(laps);
    }

    /**
     * Times one invocation using the system ticker. Task failures propagate unchanged.
     *
     * @param task the action to run
     * @return its elapsed duration
     * @throws NullPointerException if task is null
     */
    public static Duration measure(Runnable task) {
        return measure(Ticker.system(), task);
    }

    /**
     * Times one invocation using the given ticker. Task failures propagate unchanged.
     *
     * @param ticker the nanosecond source
     * @param task   the action to run
     * @return its elapsed duration
     * @throws NullPointerException  if either argument is null
     * @throws IllegalStateException if the ticker moved backwards
     */
    public static Duration measure(Ticker ticker, Runnable task) {
        requireNonNull(task, "task");
        long start = requireNonNull(ticker, "ticker").read();
        task.run();
        return Duration.ofNanos(nanosBetween(start, ticker.read()));
    }

    /**
     * Times one invocation using the system ticker. Task failures propagate unchanged.
     *
     * @param task the operation to run
     * @param <T>  the result type
     * @return the result, possibly containing a null value, and its elapsed duration
     * @throws NullPointerException if task is null
     */
    public static <T> TimedResult<T> measure(Supplier<? extends T> task) {
        return measure(Ticker.system(), task);
    }

    /**
     * Times one invocation using the given ticker. Task failures propagate unchanged.
     *
     * @param ticker the nanosecond source
     * @param task   the operation to run
     * @param <T>    the result type
     * @return the result, possibly containing a null value, and its elapsed duration
     * @throws NullPointerException  if either argument is null
     * @throws IllegalStateException if the ticker moved backwards
     */
    public static <T> TimedResult<T> measure(Ticker ticker, Supplier<? extends T> task) {
        requireNonNull(task, "task");
        long start = requireNonNull(ticker, "ticker").read();
        T value = task.get();
        return new TimedResult<>(value, Duration.ofNanos(nanosBetween(start, ticker.read())));
    }

    private static long nanosBetween(long start, long end) {
        // Signed subtraction also handles a wrap across Long.MAX_VALUE.
        long nanos = end - start;
        checkState(nanos >= 0, "Ticker moved backwards or interval exceeds Long.MAX_VALUE nanoseconds");
        return nanos;
    }
}
