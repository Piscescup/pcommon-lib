package io.github.piscescup.pcommon.lang.exception;

import java.util.*;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Utility methods for inspecting the cause chain of a {@link Throwable}.
 *
 * <p>Traversal starts with the supplied throwable itself and follows
 * {@link Throwable#getCause()} from outermost to innermost. Previously visited
 * instances are tracked by object identity, so traversal terminates safely
 * before revisiting any instance even on cyclic cause chains or when
 * {@code equals} is overridden. Suppressed exceptions returned by
 * {@link Throwable#getSuppressed()} are not part of the cause chain.
 *
 * <pre>{@code
 * List<Throwable> chain = ExceptionUtils.getCauseChain(error);
 * Throwable root = ExceptionUtils.getRootCause(error);
 * Optional<IllegalStateException> cause =
 *     ExceptionUtils.findCause(error, IllegalStateException.class);
 * }</pre>
 *
 * <p>All methods require non-null arguments and throw {@link NullPointerException}
 * otherwise. Lists returned by {@link #getCauseChain(Throwable)} are immutable
 * and nonempty. This class cannot be instantiated, holds no mutable state, and is
 * thread-safe.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ExceptionUtils {
    private ExceptionUtils() {
    }

    /**
     * Collects the causes from outermost to innermost.
     *
     * @param error the starting throwable
     * @return an immutable, nonempty list of distinct instances
     */
    public static List<Throwable> getCauseChain(Throwable error) {
        requireNonNull(error, "error");
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        var chain = new ArrayList<Throwable>();
        for (Throwable current = error; current != null && seen.add(current); current = current.getCause()) {
            chain.add(current);
        }
        return List.copyOf(chain);
    }

    /**
     * Finds the innermost reachable cause.
     *
     * @param error the starting throwable
     * @return the last distinct cause, or the original throwable when it has no cause
     */
    public static Throwable getRootCause(Throwable error) {
        return getCauseChain(error).getLast();
    }

    /**
     * Finds the first throwable assignable to the requested type.
     *
     * @param error the starting throwable
     * @param type  the requested exception or error class
     * @param <T>   the requested throwable type
     * @return the first match, or an empty result
     */
    public static <T extends Throwable> Optional<T> findCause(Throwable error, Class<T> type) {
        requireNonNull(type, "type");
        for (Throwable cause : getCauseChain(error)) {
            if (type.isInstance(cause)) return Optional.of(type.cast(cause));
        }
        return Optional.empty();
    }
}
