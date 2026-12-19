package io.github.piscescup.pcommon.util;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import static java.util.Objects.requireNonNull;

/**
 * A thread-safe, deferred computation that caches its first successful
 * result, including null. Failed attempts propagate their exceptions and
 * leave the computation available for a later attempt.
 *
 * <p>At most one thread evaluates the initializer at a time. Recursive
 * initialization of the same instance on that thread is rejected. Initializers
 * must avoid cyclic waits between different instances.
 *
 * <pre>{@code
 * Lazy<String> name = Lazy.of(() -> "  Alice  ");
 * Lazy<Integer> length = name.map(String::strip).map(String::length);
 * name.isInitialized(); // false
 * length.get();         // 5
 * name.isInitialized(); // true
 * }</pre>
 *
 * <p>Each derived lazy value maintains its own initialization state. A failed
 * mapping can retry without evaluating an already initialized source again.
 *
 * @implNote A null initializer marks a published value. The volatile write
 * releases the supplier and makes the value visible to subsequent readers.
 * @param <T> the result type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Lazy<T> implements Supplier<T> {
    private volatile Supplier<? extends T> initializer;
    private boolean evaluating;
    private T value;

    private Lazy(Supplier<? extends T> initializer) {
        this.initializer = requireNonNull(initializer, "initializer");
    }

    /**
     * Defers a computation until its first use.
     *
     * @param initializer the computation to evaluate
     * @param <T>         the result type
     * @return a new uninitialized lazy value
     * @throws NullPointerException if the initializer is null
     */
    public static <T> Lazy<T> of(Supplier<? extends T> initializer) {
        return new Lazy<>(initializer);
    }

    /**
     * Checks whether a successful attempt has completed without starting one.
     *
     * @return true after publication, including publication of null
     */
    public boolean isInitialized() {
        return initializer == null;
    }

    /**
     * Returns the cached value, evaluating the initializer if needed.
     * A caller waiting for a failed attempt may make the next attempt.
     *
     * @return the published value, possibly null
     * @throws IllegalStateException if the initializer recursively requests this value
     */
    @Override
    public T get() {
        return isInitialized() ? value : initialize();
    }

    private synchronized T initialize() {
        if (isInitialized()) return value;
        if (evaluating) throw new IllegalStateException("Recursive lazy initialization");
        evaluating = true;
        try {
            value = initializer.get();
            initializer = null;
            return value;
        } finally {
            evaluating = false;
        }
    }

    /**
     * Defers transformation of the source value until the derived value is read.
     *
     * @param mapper the transformation, which may return null
     * @param <U>    the mapped type
     * @return an independent lazy value
     * @throws NullPointerException if the mapper is null
     */
    public <U> Lazy<U> map(Function<? super T, ? extends U> mapper) {
        requireNonNull(mapper, "mapper");
        return of(() -> mapper.apply(get()));
    }

    /**
     * Defers both selecting and reading a second lazy value.
     *
     * @param mapper the function selecting a non-null lazy value
     * @param <U>    the mapped type
     * @return a lazy value that reads the selected computation on demand
     * @throws NullPointerException if the mapper is null
     */
    public <U> Lazy<U> flatMap(Function<? super T, ? extends Lazy<? extends U>> mapper) {
        requireNonNull(mapper, "mapper");
        return of(() -> requireNonNull(mapper.apply(get()), "mapper returned null").get());
    }

    /**
     * Forces evaluation and wraps the result.
     *
     * @return an empty optional for a null result, otherwise the result
     */
    public Optional<T> toOptional() {
        return Optional.ofNullable(get());
    }
}
