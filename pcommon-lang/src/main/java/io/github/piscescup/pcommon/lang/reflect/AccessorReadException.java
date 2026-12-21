package io.github.piscescup.pcommon.lang.reflect;

/**
 * Wraps a checked exception thrown while reading a resolved accessor.
 * The original failure is available via {@link #getCause()}. Unchecked
 * exceptions and errors from the selected member propagate unchanged.
 *
 * @see AccessorRef
 * @since 1.0.0
 */
public final class AccessorReadException extends IllegalStateException {
    private static final long serialVersionUID = 1L;

    AccessorReadException(Class<?> owner, String name, Throwable cause) {
        super("Cannot read " + owner.getTypeName() + "#" + name, cause);
    }
}
