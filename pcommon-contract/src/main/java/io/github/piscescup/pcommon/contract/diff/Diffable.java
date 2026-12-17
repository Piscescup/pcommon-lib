package io.github.piscescup.pcommon.contract.diff;

/**
 * Compares this state with another state. The receiver of {@code before.diff(after)}
 * is the baseline. The result can be a {@link Difference} or any other
 * domain-specific description of the changes.
 *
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
