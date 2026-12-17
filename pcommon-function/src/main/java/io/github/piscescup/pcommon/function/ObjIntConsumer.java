package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Represents an operation that accepts an object-valued argument and a
 * {@code int}-valued argument and returns no result.
 *
 * <p>Unlike most other functional interfaces, this interface is expected to
 * operate via side effects.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(Object, int)}.
 *
 * @param <X> the type of the object argument
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ObjIntConsumer<X>
    extends java.util.function.ObjIntConsumer<X> {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x     the object argument
     * @param value the {@code int}-valued argument
     */
    void accept(X x, int value);

    /**
     * Partially applies the object argument to this consumer.
     *
     * @param x the object argument to bind
     * @return a consumer accepting the remaining primitive value
     * @throws NullPointerException if {@code x} is {@code null}
     */
    default IntConsumer accept(X x) {
        NullValidation.requireNonNull(x);
        return value -> accept(x, value);
    }

    /**
     * Returns a composed consumer that performs this operation followed by
     * the {@code after} operation.
     *
     * @param after the operation to perform after this operation
     * @return the composed consumer
     * @throws NullPointerException if {@code after} is {@code null}
     */
    default ObjIntConsumer<X> andThen(ObjIntConsumer<? super X> after) {
        NullValidation.requireNonNull(after);
        return (x, value) -> {
            accept(x, value);
            after.accept(x, value);
        };
    }

    /**
     * Returns the curried form of this consumer.
     *
     * @return a function that accepts the object argument and returns a
     * consumer accepting the primitive argument
     */
    default Function<X, IntConsumer> curried() {
        return x -> value -> accept(x, value);
    }

    /**
     * Returns a consumer that performs no operation.
     *
     * @param <X> the type of the object argument
     * @return an empty consumer
     */
    static <X> ObjIntConsumer<X> empty() {
        return (x, value) -> {
        };
    }

    /**
     * Returns the given consumer.
     *
     * @param consumer the consumer to return
     * @param <X>      the type of the object argument
     * @return the given consumer
     * @throws NullPointerException if {@code consumer} is {@code null}
     */
    static <X> ObjIntConsumer<X> of(ObjIntConsumer<X> consumer) {
        NullValidation.requireNonNull(consumer);
        return consumer;
    }

    /**
     * Narrows the given consumer to a specific object argument type.
     *
     * @param consumer the consumer to narrow
     * @param <X>      the target object argument type
     * @return the narrowed consumer
     * @throws NullPointerException if {@code consumer} is {@code null}
     */
    @SuppressWarnings("unchecked")
    static <X> ObjIntConsumer<X> narrow(
        ObjIntConsumer<? super X> consumer
    ) {
        NullValidation.requireNonNull(consumer);
        return (ObjIntConsumer<X>) consumer;
    }

    /**
     * Takes a snapshot of the consumers in iteration order. Each invocation
     * calls the same consumer instances, even if the original collection changes.
     *
     * @param consumers the consumers to execute
     * @param <X>       the type of the object argument
     * @return a consumer that executes all supplied consumers
     * @throws NullPointerException if the collection or any consumer is
     *                              {@code null}
     */
    static <X> @NotNull ObjIntConsumer<X> schedule(
        Collection<? extends ObjIntConsumer<? super X>> consumers
    ) {
        var snapshot = List.copyOf(consumers);
        if (snapshot.isEmpty()) return empty();

        return (x, value) -> {
            for (var consumer : snapshot) {
                consumer.accept(x, value);
            }
        };
    }
}

