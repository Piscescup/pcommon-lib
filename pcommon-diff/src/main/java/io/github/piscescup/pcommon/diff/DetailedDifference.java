package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.group.Creations;
import io.github.piscescup.pcommon.diff.group.Deletions;
import io.github.piscescup.pcommon.diff.group.Modifications;
import io.github.piscescup.pcommon.diff.patch.MapPatch;

import java.util.function.Predicate;

/**
 * Directed changes from an original state to a new state, retaining both the
 * identifier and affected item for each entry.
 *
 * <p>Each changed identifier occurs exactly once across {@link #created()},
 * {@link #modified()}, and {@link #deleted()}. Both identifiers and items may
 * be {@code null}. All returned groups are unmodifiable shallow snapshots;
 * retained items are shared by reference with the inputs.
 *
 * <p>When produced by comparing two inputs (such as via {@link MapDiff} or
 * {@link CollectionDiff}), creations and modifications follow the new state's
 * encounter order and deletions follow the original state's encounter order.
 * {@link #reverse()} exchanges creations and deletions while keeping each
 * group's existing iteration order, which may differ from running a fresh
 * comparison in the opposite direction.
 *
 * <pre>{@code
 * DetailedDifference<String, Integer> diff =
 *         MapDiff.between(Map.of("a", 1, "b", 2), Map.of("b", 3, "c", 4));
 * var patch = diff.filterIdentifiers(id -> !id.equals("a")).toPatch();
 * }</pre>
 *
 * @apiNote Use {@link #identifiers()} when only changed keys are needed, or
 * {@link #toPatch()} to produce a conflict-checked {@link MapPatch} containing
 * only the recorded changes.
 *
 * @param <I> the identifier type
 * @param <T> the item type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see MapDiff
 * @see CollectionDiff
 * @see MapPatch#from(DetailedDifference)
 * @since 1.0.0
 */
public interface DetailedDifference<I, T> extends Difference<Change<I, T>> {
    /**
     * {@return changes for identifiers found only in the new state}
     */
    @Override
    Creations<I, T> created();

    /**
     * {@return changes for identifiers whose items differ under the comparison policy}
     */
    @Override
    Modifications<I, T> modified();

    /**
     * {@return changes for identifiers found only in the original state}
     */
    @Override
    Deletions<I, T> deleted();

    /**
     * {@return an unmodifiable difference of identifiers in the same groups and order}
     */
    Difference<I> identifiers();

    /**
     * Inverts the recorded changes without rerunning the comparison. Creations
     * and deletions exchange roles. Each group keeps its own iteration order,
     * which can differ from a fresh comparison in the opposite direction.
     *
     * @return the inverse difference
     */
    DetailedDifference<I, T> reverse();

    /**
     * Tests each change once, visiting creations, modifications and deletions
     * in that order. The retained changes keep their original group and order.
     *
     * @param predicate the changes to retain
     * @return the selected changes
     * @throws NullPointerException if the predicate is null
     */
    DetailedDifference<I, T> filter(Predicate<? super Change<I, T>> predicate);

    /**
     * Selects by identifier in the order used by {@link #filter}.
     *
     * @param predicate the identifiers to retain, possibly including null
     * @return the selected changes
     * @throws NullPointerException if the predicate is null
     */
    DetailedDifference<I, T> filterIdentifiers(Predicate<? super I> predicate);

    /**
     * {@return a patch for the recorded changes only}
     * Filtered-out changes and items considered equivalent are omitted.
     */
    default MapPatch<I, T> toPatch() {
        return MapPatch.from(this);
    }
}
