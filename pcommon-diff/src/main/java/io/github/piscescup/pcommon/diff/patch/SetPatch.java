package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.MapDiff;
import io.github.piscescup.pcommon.diff.SetDiff;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Reversible membership changes captured by a {@link SetDiff}. Strict
 * application requires additions to be absent and removals to be present.
 * Unrelated elements are retained. Null elements are supported.
 *
 * <pre>{@code
 * var patch = SetDiff.between(Set.of("a"), Set.of("b")).toPatch();
 * var changed = patch.applyTo(Set.of("a", "extra"));
 * var original = patch.reverse().applyTo(changed);
 * }</pre>
 *
 * <p>The result preserves surviving elements in target order, followed by
 * additions in encounter order. Reversal restores membership, which does
 * not imply restoration of the original iteration order.
 *
 * @implNote A membership map uses each element as both identifier and
 * value so {@link MapPatch} can perform the same checks for nulls and
 * compound conflicts as for ordinary maps.
 * @param <T> the element type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class SetPatch<T> implements Patch<Set<T>> {
    private final MapPatch<T, T> membership;

    private SetPatch(MapPatch<T, T> membership) {
        this.membership = membership;
    }

    /**
     * Creates a patch from the selected membership changes.
     *
     * @param difference the membership comparison
     * @param <T>        the element type
     * @return a reusable patch
     */
    public static <T> SetPatch<T> from(SetDiff<T> difference) {
        Objects.requireNonNull(difference, "difference");
        return new SetPatch<>(MapDiff.between(index(difference.deleted()), index(difference.created())).toPatch());
    }

    /**
     * Checks whether all membership changes can be applied strictly.
     *
     * @param target the current set
     * @return true when no precondition conflicts
     */
    public boolean canApplyTo(Set<? extends T> target) {
        return membership.canApplyTo(index(target));
    }

    /**
     * Lists unexpected additions first and missing removals second.
     *
     * @param target the current set
     * @return immutable conflicts with the affected elements as identifiers
     */
    public List<PatchConflict<T, T>> conflicts(Set<? extends T> target) {
        return membership.conflicts(index(target));
    }

    /**
     * Applies all changes to a copy of the supplied set.
     *
     * @param target the current set
     * @return an immutable updated set
     * @throws PatchConflictException if any membership check fails
     */
    @Override
    public Set<T> applyTo(Set<T> target) {
        return applyTo(target, ConflictPolicy.FAIL);
    }

    /**
     * Applies the specified policy. Both skip and overwrite leave an already
     * present addition or already absent removal in its requested state.
     *
     * @param target the current set
     * @param policy the handling of membership conflicts
     * @return an immutable updated set
     * @throws PatchConflictException for conflicts under {@link ConflictPolicy#FAIL}
     */
    public Set<T> applyTo(Set<? extends T> target, ConflictPolicy policy) {
        return membership.applyTo(index(target), policy).keySet();
    }

    /**
     * Swaps additions and removals.
     *
     * @return the inverse patch
     */
    @Override
    public SetPatch<T> reverse() {
        return new SetPatch<>(membership.reverse());
    }

    private static <T> LinkedHashMap<T, T> index(Set<? extends T> elements) {
        var result = new LinkedHashMap<T, T>();
        for (T element : elements) {
            if (result.containsKey(element)) throw new IllegalArgumentException("Duplicate element");
            result.put(element, element);
        }
        return result;
    }
}
