package io.github.piscescup.pcommon.util.counter;


import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

/**
 * A mutable numeric counter. Increments, decrements, additions and subtractions
 * follow Java {@code long} arithmetic, wrapping around on overflow.
 * For example, subtracting one from {@link Long#MIN_VALUE} yields
 * {@link Long#MAX_VALUE}.
 *
 * <p>Thread safety and atomicity depend on the implementation. Use
 * {@link #simple()} for single-threaded use and {@link #atomic()} for
 * concurrent updates.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Counter {

    /**
     * Increments the current value of the counter by one.
     */
    void increment();

    /**
     * Decrements the current value of the counter by one.
     */
    void decrement();

    /**
     * Gets the current value of the counter.
     *
     * @return the current value.
     */
    long getValue();

    /**
     * Sets the counter to a new value.
     *
     * @param newValue the value to set.
     */
    void set(long newValue);

    /**
     * Increments the value by one and returns the new value.
     *
     * @return the updated value.
     */
    long incrementAndGet();

    /**
     * Decrements the value by one and returns the new value.
     *
     * @return the updated value.
     */
    long decrementAndGet();

    /**
     * Adds the given amount and returns the new value.
     *
     * @param delta the amount to add.
     * @return the updated value.
     */
    long addAndGet(long delta);

    /**
     * Subtracts the given amount and returns the new value.
     *
     * @param delta the amount to subtract.
     * @return the updated value.
     */
    long subtractAndGet(long delta);

    /**
     * Resets the counter to its initial value.
     */
    void reset();

    /**
     * Retrieves the current value of the counter.
     *
     * @return the current value of the counter.
     */
    long get();

    /**
     * Creates a thread-safe counter with atomic updates.
     *
     * @return a new {@link AtomicCounter} initialized to zero
     */
    @Contract(" -> new")
    static @NotNull Counter atomic() {
        return AtomicCounter.create();
    }

    /**
     * Creates a counter for single-threaded use. Sharing it across threads
     * requires external synchronization.
     *
     * @return a new {@link SimpleCounter} initialized to zero
     */
    @Contract(" -> new")
    static @NotNull Counter simple() {
        return SimpleCounter.create();
    }

}
