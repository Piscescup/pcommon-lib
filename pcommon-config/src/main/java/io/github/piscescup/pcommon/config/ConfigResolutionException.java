package io.github.piscescup.pcommon.config;

import java.io.Serial;
import java.util.Optional;

/**
 * Thrown by {@link Config#get(ConfigDefinition)} and
 * {@link ConfigResolution#getOrThrow()} when a present value fails conversion or
 * validation.
 *
 * <p>The detail message formats the failure stage, mapped key, origin source name
 * (followed by the original key in parentheses when the origin is a
 * {@link ConfigOrigin.Source}), and the failure description. Missing keys do not throw
 * this exception; they throw {@link java.util.NoSuchElementException} instead.
 *
 * <p>The cause, if present, is the original runtime exception thrown by a converter or
 * validator callback and may itself contain sensitive raw input. Call
 * {@link #failure()} to inspect the structured {@link ConfigResolution.Failure} when
 * available.
 *
 * <pre>{@code
 * try {
 *     int port = config.get(portDef);
 * } catch (ConfigResolutionException ex) {
 *     ex.failure().ifPresent(f ->
 *         logger.warn("Config {} failed at {} from {}", f.key(), f.stage(), f.origin().sourceName())
 *     );
 * }
 * }</pre>
 *
 * @apiNote This class is {@code final} and declares no public constructors; instances
 * are produced solely by {@link ConfigResolution#getOrThrow()} (and, through it,
 * {@link Config#get(ConfigDefinition)}). The structured failure reference is
 * {@code transient}, so {@link #failure()} returns {@link Optional#empty()} after
 * Java deserialization, while the inherited detail message and cause are retained
 * according to standard {@link Throwable} serialization.
 * @since 1.0.0
 */
public final class ConfigResolutionException extends IllegalArgumentException {
    @Serial
    private static final long serialVersionUID = 1L;

    private final transient ConfigResolution.Failure<?> failure;

    ConfigResolutionException(ConfigResolution.Failure<?> failure) {
        super(message(failure), failure.cause().orElse(null));
        this.failure = failure;
    }

    private static String message(ConfigResolution.Failure<?> failure) {
        var origin = failure.origin();
        String source = origin.sourceName();
        if (origin instanceof ConfigOrigin.Source entry) {
            source += " (" + entry.originalKey() + ")";
        }
        return failure.stage() + " failed for '" + failure.key() + "' from " + source + ": " + failure.message();
    }

    /**
     * {@return the original structured failure, empty after Java deserialization}
     */
    public Optional<ConfigResolution.Failure<?>> failure() {
        return Optional.ofNullable(failure);
    }
}
