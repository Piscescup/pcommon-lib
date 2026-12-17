package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.DetailedDifference;
import io.github.piscescup.pcommon.diff.MapDiff;
import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static java.util.Objects.requireNonNull;

/**
 * A reusable patch for a map keyed by the identifiers in a detailed difference.
 * A creation expects an absent key. A modification or deletion expects a
 * present key with the recorded original value. Checks use
 * {@link Objects#equals(Object, Object)} even if the comparison used a custom
 * predicate. Keys omitted from the difference are never checked or changed.
 *
 * <p>Each operation copies the target in encounter order using
 * {@link LinkedHashMap} key equality. Null keys and values are supported.
 * Results are unmodifiable shallow snapshots. Surviving target entries keep
 * their positions. New keys are appended in creation order, followed by
 * missing modifications applied under {@link ConflictPolicy#OVERWRITE}.
 * The patch retains item references. For mutable items, capture copies with
 * {@link io.github.piscescup.pcommon.diff.MapSnapshot} before comparing.
 *
 * <p>Patch equality includes the order of changes within each group.
 * Equal {@link MapDiff} instances can produce unequal patches when their
 * changes occur in different orders. This order determines the sequence
 * of reported conflicts and the order in which new keys are appended.
 * Keys and items must retain stable equality and hash codes while the
 * patch is used as a hash key.
 *
 * <pre>{@code
 * var original = Map.of("port", 8080);
 * var patch = MapDiff.between(original, Map.of("port", 9090)).toPatch();
 * var updated = patch.applyTo(original);
 * var restored = patch.reverse().applyTo(updated);
 * }</pre>
 *
 * @param <I> the identifier (map key) type
 * @param <T> the item (map value) type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MapPatch<I, T> implements Patch<Map<I, T>> {
    private final Collection<Creation<I, T>> created;
    private final Collection<Modification<I, T>> modified;
    private final Collection<Deletion<I, T>> deleted;

    private MapPatch(Collection<Creation<I, T>> created, Collection<Modification<I, T>> modified,
                     Collection<Deletion<I, T>> deleted) {
        this.created = created;
        this.modified = modified;
        this.deleted = deleted;
    }

    /**
     * Captures the changes in group order. Each identifier, including
     * {@code null}, may occur at most once across the three groups.
     *
     * @param difference the changes to apply
     * @param <I>        the identifier type
     * @param <T>        the item type
     * @return a patch retaining a shallow snapshot of the changes
     * @throws NullPointerException     if the difference, a group or a change is null
     * @throws IllegalArgumentException if a change identifier occurs more than once
     */
    public static <I, T> MapPatch<I, T> from(DetailedDifference<I, T> difference) {
        requireNonNull(difference, "difference");
        if (difference instanceof MapDiff<I, T> diff) {
            // MapDiff already owns immutable groups with disjoint identifiers.
            return new MapPatch<>(diff.created(), diff.modified(), diff.deleted());
        }
        var identifiers = new HashSet<I>();
        return new MapPatch<>(snapshot(difference.created(), identifiers),
            snapshot(difference.modified(), identifiers), snapshot(difference.deleted(), identifiers));
    }

    private static <I, C extends Change<I, ?>> List<C> snapshot(Collection<C> group, Set<I> identifiers) {
        var changes = List.copyOf(group);
        for (C change : changes) {
            if (!identifiers.add(change.identifier())) {
                throw new IllegalArgumentException("Duplicate identifier " + change.identifier());
            }
        }
        return changes;
    }

    /**
     * Checks affected keys until the first conflict.
     *
     * @param target the map to check
     * @return whether the default policy would accept the target
     * @throws NullPointerException     if the target is null
     * @throws IllegalArgumentException if the target contains duplicate equal keys
     */
    public boolean canApplyTo(Map<? extends I, ? extends T> target) {
        var copy = copyTarget(target);
        Predicate<Change<I, T>> matches = change -> matchesTarget(change, copy);
        return created.stream().allMatch(matches) && modified.stream().allMatch(matches)
            && deleted.stream().allMatch(matches);
    }

    /**
     * Checks all affected keys, visiting creations, modifications and deletions
     * in that order and preserving the encounter order of each group.
     *
     * @param target the map to check
     * @return an unmodifiable list of conflicts in check order
     * @throws NullPointerException     if the target is null
     * @throws IllegalArgumentException if the target contains duplicate equal keys
     */
    public List<PatchConflict<I, T>> conflicts(Map<? extends I, ? extends T> target) {
        return Collections.unmodifiableList(findConflicts(copyTarget(target)));
    }

    /**
     * Applies the patch using {@link ConflictPolicy#FAIL}.
     *
     * @param target the map to update
     * @return the updated, unmodifiable snapshot
     * @throws NullPointerException     if the target is null
     * @throws IllegalArgumentException if the target contains duplicate equal keys
     * @throws PatchConflictException   if any affected key differs from the recorded starting state
     */
    @Override
    public Map<I, T> applyTo(Map<I, T> target) {
        return applyTo(target, ConflictPolicy.FAIL);
    }

    /**
     * Applies changes to a copy of the target. {@link ConflictPolicy#FAIL}
     * checks the entire patch first. {@link ConflictPolicy#OVERWRITE} skips
     * checks against the recorded starting state.
     *
     * @param target the map to update
     * @param policy how to handle conflicting changes
     * @return the updated, unmodifiable snapshot
     * @throws NullPointerException     if the target or policy is null
     * @throws IllegalArgumentException if the target contains duplicate equal keys
     * @throws PatchConflictException   if conflicts exist under {@link ConflictPolicy#FAIL}
     */
    public Map<I, T> applyTo(Map<? extends I, ? extends T> target, ConflictPolicy policy) {
        requireNonNull(policy, "policy");
        var result = copyTarget(target);
        if (policy == ConflictPolicy.FAIL) {
            var conflicts = findConflicts(result);
            if (!conflicts.isEmpty()) throw new PatchConflictException(conflicts);
        }
        forEachChange(change -> {
            if (policy == ConflictPolicy.SKIP && !matchesTarget(change, result)) return;
            I id = change.identifier();
            switch (change) {
                case Creation<I, T> addition -> result.put(id, addition.item());
                case Modification<I, T> edit -> result.put(id, edit.after());
                case Deletion<I, T> _ -> result.remove(id);
            }
        });
        return Collections.unmodifiableMap(result);
    }

    /**
     * {@return a patch that inverts every recorded change}
     * After a successful strict application, this restores the previous mappings
     * but may change their iteration order. The inverse includes changes skipped
     * by {@link ConflictPolicy#SKIP} and cannot recover values displaced by
     * {@link ConflictPolicy#OVERWRITE}. To undo a specific application with
     * conflicts, compare its result to the original target.
     */
    @Override
    public MapPatch<I, T> reverse() {
        return new MapPatch<>(deleted.stream().map(Deletion::reverse).toList(),
            modified.stream().map(Modification::reverse).toList(),
            created.stream().map(Creation::reverse).toList());
    }

    /**
     * Compares the recorded changes in application order.
     *
     * @param obj the object to compare with this patch
     * @return true if the other object is a map patch with equal creations,
     * modifications and deletions in the same order within each group
     */
    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof MapPatch<?, ?> other
            && equalInOrder(created, other.created)
            && equalInOrder(modified, other.modified)
            && equalInOrder(deleted, other.deleted);
    }

    /**
     * {@return the hash code of the three ordered groups of changes}
     */
    @Override
    public int hashCode() {
        int hash = orderedHash(created);
        hash = 31 * hash + orderedHash(modified);
        return 31 * hash + orderedHash(deleted);
    }

    /**
     * {@return the change counts by group, without identifiers or item values}
     */
    @Override
    public String toString() {
        return "MapPatch[created=" + created.size() + ", modified=" + modified.size()
            + ", deleted=" + deleted.size() + "]";
    }

    // Indexed groups and lists have different equality rules. Compare both as sequences.
    private static boolean equalInOrder(Collection<?> left, Collection<?> right) {
        if (left == right) return true;
        if (left.size() != right.size()) return false;
        var other = right.iterator();
        for (var change : left) {
            if (!change.equals(other.next())) return false;
        }
        return true;
    }

    private static int orderedHash(Collection<?> changes) {
        int hash = 1;
        for (var change : changes) hash = 31 * hash + change.hashCode();
        return hash;
    }

    private LinkedHashMap<I, T> copyTarget(Map<? extends I, ? extends T> target) {
        var result = new LinkedHashMap<I, T>();
        requireNonNull(target, "target").forEach((id, value) -> {
            if (result.containsKey(id)) throw new IllegalArgumentException("Duplicate key " + id);
            result.put(id, value);
        });
        return result;
    }

    private boolean matchesTarget(Change<I, T> change, Map<I, T> target) {
        I id = change.identifier();
        T actual = target.get(id);
        return PatchConflict.matches(change, actual != null || target.containsKey(id), actual);
    }

    private List<PatchConflict<I, T>> findConflicts(Map<I, T> target) {
        var conflicts = new ArrayList<PatchConflict<I, T>>();
        forEachChange(change -> {
            I id = change.identifier();
            T actual = target.get(id);
            boolean present = actual != null || target.containsKey(id);
            if (!PatchConflict.matches(change, present, actual)) {
                conflicts.add(new PatchConflict<>(change, present, actual));
            }
        });
        return conflicts;
    }

    private void forEachChange(Consumer<Change<I, T>> action) {
        created.forEach(action);
        modified.forEach(action);
        deleted.forEach(action);
    }
}
