package io.github.piscescup.pcommon.diff.patch;

/**
 * A reversible set of changes that produces a new state without mutating
 * the supplied target.
 *
 * @param <T> the state type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public interface Patch<T> {
    /**
     * Applies this patch after checking the target against the recorded state.
     *
     * @param target the state to update
     * @return the resulting state
     * @throws PatchConflictException if the target conflicts with this patch
     */
    T applyTo(T target);

    /**
     * {@return a patch that swaps the original and resulting states of the recorded changes}
     */
    Patch<T> reverse();
}
