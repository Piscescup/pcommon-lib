package io.github.piscescup.pcommon.config;

import java.util.NoSuchElementException;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * The outcome of interpreting a single key. Only a missing result has no
 * origin. For a supplied value, {@link Config#trace(String)} gives the full
 * raw history even when interpretation failed.
 *
 * <pre>{@code
 * switch (config.resolve(port)) {
 *     case ConfigResolution.Success<Integer> success -> usePort(success.value());
 *     case ConfigResolution.Missing<Integer> missing -> reportMissing(missing.key());
 *     case ConfigResolution.Failure<Integer> failure -> report(failure.stage(), failure.origin());
 * }
 * }</pre>
 *
 * @param <T> the type requested by the definition
 * @since 1.0.0
 */
public sealed interface ConfigResolution<T> {
    /**
     * {@return the mapped key being interpreted}
     */
    String key();

    /**
     * Unwraps an already computed result without repeating any callbacks.
     *
     * @return the successful value
     * @throws NoSuchElementException if the value is missing
     * @throws ConfigResolutionException if conversion or validation failed
     */
    default T getOrThrow() {
        return switch (this) {
            case Success<T> success -> success.value();
            case Missing<T> missing -> throw Config.missing(missing.key());
            case Failure<T> failure -> throw new ConfigResolutionException(failure);
        };
    }

    /**
     * A converted source value or a typed definition default that passed validation.
     *
     * @param key the mapped key
     * @param value the non-null typed value
     * @param origin the source or definition that supplied the value
     * @param <T> the requested type
     */
    record Success<T>(String key, T value, ConfigOrigin origin) implements ConfigResolution<T> {
        /**
         * Requires a non-null key, value and origin.
         */
        public Success {
            requireNonNull(key, "key");
            requireNonNull(value, "value");
            requireNonNull(origin, "origin");
        }

        @Override
        public String toString() {
            return "Success[key=" + key + ", value=<redacted>]";
        }
    }

    /**
     * No source supplied a value and the definition has no default.
     *
     * @param key the missing key
     * @param <T> the requested type
     */
    record Missing<T>(String key) implements ConfigResolution<T> {
        /**
         * Requires a non-null key.
         */
        public Missing {
            requireNonNull(key, "key");
        }
    }

    /**
     * The operation that rejected the effective value.
     */
    enum Stage {
        /** Reading the raw text as the requested type. */
        CONVERSION,
        /** Checking a converted value or a typed default. */
        VALIDATION
    }

    /**
     * The effective value could not be used. The diagnostic summary omits
     * values and callback messages. An original exception may contain the
     * raw input and should be inspected with care.
     *
     * @param key the mapped key
     * @param origin the origin of the rejected value
     * @param stage the operation that failed
     * @param message a description of the conversion or validation rule
     * @param cause the original exception, empty for a predicate returning false
     * @param <T> the requested type
     */
    record Failure<T>(String key, ConfigOrigin origin, Stage stage, String message,
                      Optional<RuntimeException> cause) implements ConfigResolution<T> {
        /**
         * Requires all components to be non-null.
         */
        public Failure {
            requireNonNull(key, "key");
            requireNonNull(origin, "origin");
            requireNonNull(stage, "stage");
            requireNonNull(message, "message");
            requireNonNull(cause, "cause");
        }

        @Override
        public String toString() {
            return "Failure[key=" + key + ", stage=" + stage + "]";
        }
    }
}
