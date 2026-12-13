package io.github.piscescup.pcommon.function.failable;

import io.github.piscescup.pcommon.lang.validation.NullValidation;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Adapts failable operations to standard Java functional interfaces.
 * Checked throwables are wrapped in a {@link RuntimeException} with the original
 * cause. Runtime exceptions and errors propagate unchanged.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FailableFunctions {
    private FailableFunctions() {
    }

    /**
     * Adapts a failable function for use as a {@link Function}.
     *
     * @param function the operation to invoke
     * @param <X> the input type
     * @param <Y> the result type
     * @return the unchecked adapter
     */
    public static <X, Y> Function<X, Y> unchecked(FailableFunction<? super X, ? extends Y, ?> function) {
        NullValidation.requireNonNull(function);
        return x -> {
            try {
                return function.applyOrThrow(x);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        };
    }

    /**
     * Adapts a failable consumer for use as a {@link Consumer}.
     *
     * @param consumer the operation to invoke
     * @param <X> the input type
     * @return the unchecked adapter
     */
    public static <X> Consumer<X> unchecked(FailableConsumer<? super X, ?> consumer) {
        NullValidation.requireNonNull(consumer);
        return x -> {
            try {
                consumer.acceptOrThrow(x);
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        };
    }

    /**
     * Adapts a failable supplier for use as a {@link Supplier}.
     *
     * @param supplier the operation to invoke
     * @param <T> the result type
     * @return the unchecked adapter
     */
    public static <T> Supplier<T> unchecked(FailableSupplier<? extends T, ?> supplier) {
        NullValidation.requireNonNull(supplier);
        return () -> {
            try {
                return supplier.getOrThrow();
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        };
    }

    /**
     * Adapts a failable runnable for use as a {@link Runnable}.
     *
     * @param runnable the operation to invoke
     * @return the unchecked adapter
     */
    public static Runnable unchecked(FailableRunnable<?> runnable) {
        NullValidation.requireNonNull(runnable);
        return () -> {
            try {
                runnable.runOrThrow();
            } catch (RuntimeException | Error e) {
                throw e;
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        };
    }
}
