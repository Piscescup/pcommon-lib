package io.github.piscescup.pcommon.util.counter;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.Serial;
import java.io.Serializable;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A thread-safe, mutable, serializable {@link Counter} backed by an {@link AtomicLong}.
 *
 * <p>Each individual read or update operation is atomic. For a combined update and
 * read, use {@link #incrementAndGet()}, {@link #decrementAndGet()},
 * {@link #addAndGet(long)}, or {@link #subtractAndGet(long)} so the returned value
 * reflects that exact update. All arithmetic follows Java 64-bit two's-complement
 * {@code long} arithmetic and wraps around on overflow.
 *
 * <p>Instances remember the initial value supplied at construction and restore it on
 * {@link #reset()}, including after Java deserialization. Instances are created via
 * the static factory methods {@link #create()}, {@link #createFor(long)},
 * {@link #createFor(Number)}, and {@link #createFor(String)}.
 *
 * <pre>{@code
 * AtomicCounter requests = AtomicCounter.create();
 * long current = requests.incrementAndGet(); // 1L
 * requests.addAndGet(4L);                    // 5L
 * requests.reset();                          // 0L
 *
 * AtomicCounter remaining = AtomicCounter.createFor("10");
 * remaining.subtractAndGet(3L);              // 7L
 * }</pre>
 *
 * @apiNote This class does not override {@link Object#equals(Object)} or
 * {@link Object#hashCode()}, so its natural ordering via
 * {@link #compareTo(AtomicCounter)} is <em>not</em> consistent with {@code equals}.
 * In addition, {@code compareTo} reads {@code this} and {@code other} in two separate
 * operations rather than as a joint atomic snapshot. The {@link #intValue()},
 * {@link #floatValue()}, and {@link #doubleValue()} conversions cast the {@code long}
 * value directly and may narrow or lose precision for large magnitudes.
 * @implNote {@link #createFor(Number)} invokes {@link Number#longValue()} directly
 * (throwing {@link NullPointerException} for {@code null}), and
 * {@link #createFor(String)} delegates to {@link Long#parseLong(String)} (throwing
 * {@link NumberFormatException} for {@code null} or unparseable input).
 * {@link #toString()} delegates to {@link AtomicLong#toString()}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public class AtomicCounter
    extends Number
    implements Comparable<AtomicCounter>, Counter, Serializable {
    @Serial
    private static final long serialVersionUID = 112445645L;

    /**
     * The value of the counter.
     */
    private final AtomicLong value;
    /**
     * The default value of the counter.
     */
    private final long defaultValue;

    /**
     * Constructs a new counter with a specified initial and default value.
     *
     * @param initialValue the value to start with, which also serves as the reset value.
     */
    private AtomicCounter(final long initialValue) {
        this.value = new AtomicLong(initialValue);
        this.defaultValue = initialValue;
    }

    // --- Factory Methods ---

    /**
     * Creates a new AtomicCounter starting at zero.
     *
     * @return a new counter instance.
     */
    @Contract(" -> new")
    public static @NotNull AtomicCounter create() {
        return new AtomicCounter(0);
    }

    /**
     * Creates a new AtomicCounter with a specified initial value.
     *
     * @param initialValue the initial value.
     * @return a new counter instance.
     */
    @Contract("_ -> new")
    public static @NotNull AtomicCounter createFor(final long initialValue) {
        return new AtomicCounter(initialValue);
    }

    /**
     * Creates a new AtomicCounter from a Number object.
     *
     * @param initialValue the initial value, must not be null.
     * @return a new counter instance.
     */
    @Contract("_ -> new")
    public static @NotNull AtomicCounter createFor(@NotNull final Number initialValue) {
        return new AtomicCounter(initialValue.longValue());
    }

    /**
     * Creates a new AtomicCounter from a String representation of a number.
     *
     * @param initialValue the string to be converted to a long.
     * @return a new counter instance.
     * @throws NumberFormatException if the string cannot be parsed as a long.
     */
    @Contract("_ -> new")
    public static @NotNull AtomicCounter createFor(@NotNull final String initialValue) {
        return new AtomicCounter(Long.parseLong(initialValue));
    }


    // --- Core Atomic Operations ---

    /**
     * Atomically adds the given value to the current value.
     *
     * @param delta the value to add.
     * @return the updated value.
     */
    public long addAndGet(long delta) {
        return this.value.addAndGet(delta);
    }

    /**
     * Retrieves the current value of the counter.
     *
     * @return the current value of the counter as a long.
     */
    @Override
    public long getValue() {
        return this.value.longValue();
    }

    /**
     * Atomically increments the current value by one and returns the updated value.
     * This method is thread-safe and can be used in a multi-threaded environment.
     *
     * @return the updated value after incrementing.
     */
    @Override
    public long incrementAndGet() {
        return this.addAndGet(1);
    }

    /**
     * Atomically decrements the current value by one and returns the updated value.
     * This method is thread-safe and can be used in a multi-threaded environment.
     *
     * @return the updated value after decrementing
     */
    @Override
    public long decrementAndGet() {
        return this.addAndGet(-1);
    }

    /**
     * Atomically subtracts the given value using wrapping {@code long} arithmetic.
     *
     * @param delta the value to subtract
     * @return the updated value
     */
    @Override
    public long subtractAndGet(long delta) {
        return this.value.addAndGet(-delta);
    }

    /**
     * Gets the current value.
     *
     * @return the current value.
     */
    @Override
    public long get() {
        return this.value.get();
    }

    /**
     * Sets the value to a new value.
     *
     * @param newValue the new value.
     */
    public void set(long newValue) {
        this.value.set(newValue);
    }

    /**
     * Resets the counter to its initial value. This operation is thread-safe.
     */
    public void reset() {
        this.value.set(this.defaultValue);
    }

    // --- Implementation of Number ---

    @Override
    public int intValue() {
        return (int) get();
    }

    @Override
    public long longValue() {
        return get();
    }

    @Override
    public float floatValue() {
        return (float) get();
    }

    @Override
    public double doubleValue() {
        return (double) get();
    }

    @Override
    public void increment() {
        this.value.incrementAndGet();
    }

    @Override
    public void decrement() {
        this.value.decrementAndGet();
    }

    @Override
    public int compareTo(@NotNull AtomicCounter other) {
        return Long.compare(this.get(), other.get());
    }

    @Override
    public String toString() {
        return this.value.toString();
    }
}
