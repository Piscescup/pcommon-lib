package io.github.piscescup.pcommon.config;

import java.io.Serial;
import java.util.Optional;

/**
 * Thrown by {@link Config#get(ConfigDefinition)} or {@link ConfigResolution#getOrThrow()}
 * when a present value fails conversion or validation. The exception message
 * includes the key, stage and origin name. The cause, if present, is the original
 * callback exception and may itself contain sensitive input.
 *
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
