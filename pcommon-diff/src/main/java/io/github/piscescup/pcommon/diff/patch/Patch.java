package io.github.piscescup.pcommon.diff.patch;

/**
 * A reusable, reversible set of changes that derives a new state without
 * mutating the supplied target.
 *
 * <p>Applying a patch checks the target against the recorded starting state and
 * fails with {@link PatchConflictException} if the target conflicts with the
 * patch. Calling {@link #reverse()} yields a patch that swaps the original and
 * resulting states of the recorded changes.
 *
 * <pre>{@code
 * Patch<Map<String, Integer>> patch = MapDiff.between(before, after).toPatch();
 * Map<String, Integer> updated = patch.applyTo(before);
 * Map<String, Integer> restored = patch.reverse().applyTo(updated);
 * }</pre>
 *
 * @apiNote {@link MapPatch} is the built-in implementation for
 * {@link java.util.Map} states and additionally supports non-throwing conflict
 * inspection ({@link MapPatch#canApplyTo(java.util.Map)},
 * {@link MapPatch#conflicts(java.util.Map)}) and configurable
 * {@link ConflictPolicy} application.
 *
 * @param <T> the state type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see MapPatch
 * @see PatchConflictException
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
