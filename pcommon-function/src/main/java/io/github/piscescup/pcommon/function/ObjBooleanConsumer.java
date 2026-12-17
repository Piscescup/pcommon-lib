package io.github.piscescup.pcommon.function;

import io.github.piscescup.pcommon.function.primitive.BooleanConsumer;
import io.github.piscescup.pcommon.lang.validation.NullValidation;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/**
 * Represents an operation that accepts an object-valued argument and a
 * {@code boolean}-valued argument and returns no result.
 *
 * <p>Unlike most other functional interfaces, this interface is expected to
 * operate via side effects.
 *
 * <p>This is a <a href="package-summary.html">functional interface</a>
 * whose functional method is {@link #accept(Object, boolean)}.
 *
 * @param <X> the type of the object argument
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface ObjBooleanConsumer<X> {

    /**
     * Performs this operation on the given arguments.
     *
     * @param x     the object argument
     * @param value the {@code boolean}-valued argument
     */
    void accept(X x, boolean value);

    /**
     * Partially applies the object argument to this consumer.
     *
     * @param x the object argument to bind
     * @return a consumer accepting the remaining primitive value
     * @throws NullPointerException if {@code x} is {@code null}
     */
    default BooleanConsumer accept(X x) {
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
    default ObjBooleanConsumer<X> andThen(ObjBooleanConsumer<? super X> after) {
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
    default Function<X, BooleanConsumer> curried() {
        return x -> value -> accept(x, value);
    }

    /**
     * Returns a consumer that performs no operation.
     *
     * @param <X> the type of the object argument
     * @return an empty consumer
     */
    static <X> ObjBooleanConsumer<X> empty() {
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
    static <X> ObjBooleanConsumer<X> of(ObjBooleanConsumer<X> consumer) {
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
    static <X> ObjBooleanConsumer<X> narrow(
        ObjBooleanConsumer<? super X> consumer
    ) {
        NullValidation.requireNonNull(consumer);
        return (ObjBooleanConsumer<X>) consumer;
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
    static <X> @NotNull ObjBooleanConsumer<X> schedule(
        Collection<? extends ObjBooleanConsumer<? super X>> consumers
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

