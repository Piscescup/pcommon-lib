package io.github.piscescup.pcommon.contract.diff;

/**
 * Compares this state with another state and returns a description of the changes.
 *
 * <p>This is a {@link FunctionalInterface} whose functional method is
 * {@link #diff(Object)}. In {@code before.diff(after)}, the receiver ({@code before})
 * is the baseline and the argument ({@code after}) is the target state. The result
 * type {@code D} can be a {@link Difference} or any other domain-specific summary of
 * the changes.
 *
 * <pre>{@code
 * Diffable<Set<String>, Difference<String>> baseline = after -> ...;
 * Difference<String> changes = baseline.diff(updated);
 * }</pre>
 *
 * @apiNote This interface does not require {@code diff} to be symmetric or prescribe
 * handling of {@code null} arguments; implementations should document their equality
 * policy, nullability rules, and thread safety.
 * @param <T> the state accepted for comparison
 * @param <D> the comparison result
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface Diffable<T, D> {
    /**
     * Describes changes from this state to the supplied state.
     *
     * @param after the new state
     * @return the differences in the direction from this state to {@code after}
     */
    D diff(T after);
}
