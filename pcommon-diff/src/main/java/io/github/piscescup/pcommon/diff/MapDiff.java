package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.collect.MapUtils;
import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;
import io.github.piscescup.pcommon.diff.group.Creations;
import io.github.piscescup.pcommon.diff.group.Deletions;
import io.github.piscescup.pcommon.diff.group.Modifications;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

import static java.util.Objects.requireNonNull;

/**
 * A directed comparison by key. A key mapped to {@code null} is present.
 * Keys are matched using {@link LinkedHashMap} equality, even for inputs
 * with a custom comparator or identity semantics. Reordering entries alone
 * produces no changes.
 *
 * <p>Equality and hashing use the recorded changes in each group, ignoring
 * encounter order. Order still determines iteration and can distinguish
 * the patches returned by {@link #toPatch()}. Keys and items are shared.
 * Keep their equality and hash codes stable while using a difference as
 * a key in a hash-based collection.
 *
 * <pre>{@code
 * var changes = MapDiff.between(Map.of("port", 8080), Map.of("port", 9090));
 * var port = changes.modified().find("port").orElseThrow();
 * port.before(); // 8080
 * port.after();  // 9090
 * }</pre>
 *
 * @param <I> the identifier (map key) type
 * @param <T> the item (map value) type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MapDiff<I, T> implements DetailedDifference<I, T> {
    private final Creations<I, T> created;
    private final Modifications<I, T> modified;
    private final Deletions<I, T> deleted;

    /**
     * Compares values of matching keys with {@link Objects#equals(Object, Object)}.
     *
     * @param before the original state
     * @param after  the new state
     * @param <I>    the key type
     * @param <T>    the value type
     * @return the changes from before to after
     * @throws NullPointerException     if either map is null
     * @throws IllegalArgumentException if equal keys occur more than once in either input
     */
    public static <I, T> MapDiff<I, T> between(
        Map<? extends I, ? extends T> before, Map<? extends I, ? extends T> after
    ) {
        return between(before, after, Objects::equals);
    }

    /**
     * Compares values once per common key, in the new map's encounter order.
     * The predicate receives the original and new values, including any nulls.
     *
     * @param before   the original state
     * @param after    the new state
     * @param sameItem returns true when a pair should be considered unchanged
     * @param <I>      the key type
     * @param <T>      the value type
     * @return the changes from before to after
     * @throws NullPointerException     if either map or the predicate is null
     * @throws IllegalArgumentException if equal keys occur more than once in either input
     */
    public static <I, T> MapDiff<I, T> between(
        Map<? extends I, ? extends T> before, Map<? extends I, ? extends T> after,
        BiPredicate<? super T, ? super T> sameItem
    ) {
        requireNonNull(before, "before");
        requireNonNull(after, "after");
        requireNonNull(sameItem, "sameItem");
        return new MapDiff<>(MapUtils.mapKeys(before, Function.identity()),
            MapUtils.mapKeys(after, Function.identity()), sameItem);
    }

    // Both maps are already indexed with LinkedHashMap semantics. CollectionDiff
    // can pass its indexes here without copying them a second time.
    MapDiff(Map<I, T> before, Map<I, T> after, BiPredicate<? super T, ? super T> sameItem) {
        var additions = new LinkedHashMap<I, Creation<I, T>>();
        var edits = new LinkedHashMap<I, Modification<I, T>>();
        var removals = new LinkedHashMap<I, Deletion<I, T>>();
        after.forEach((id, item) -> {
            if (!before.containsKey(id)) {
                additions.put(id, new Creation<>(id, item));
            } else {
                T previous = before.get(id);
                if (!sameItem.test(previous, item)) {
                    edits.put(id, new Modification<>(id, previous, item));
                }
            }
        });
        before.forEach((id, item) -> {
            if (!after.containsKey(id)) removals.put(id, new Deletion<>(id, item));
        });
        created = new IndexedGroup.Created<>(additions);
        modified = new IndexedGroup.Modified<>(edits);
        deleted = new IndexedGroup.Deleted<>(removals);
    }

    private MapDiff(Creations<I, T> created, Modifications<I, T> modified, Deletions<I, T> deleted) {
        this.created = created;
        this.modified = modified;
        this.deleted = deleted;
    }

    @Override
    public MapDiff<I, T> reverse() {
        return new MapDiff<>(deleted.reverse(), modified.reverse(), created.reverse());
    }

    @Override
    public MapDiff<I, T> filter(Predicate<? super Change<I, T>> predicate) {
        return new MapDiff<>(created.filter(predicate), modified.filter(predicate), deleted.filter(predicate));
    }

    @Override
    public MapDiff<I, T> filterIdentifiers(Predicate<? super I> predicate) {
        requireNonNull(predicate, "predicate");
        return filter(change -> predicate.test(change.identifier()));
    }

    @Override
    public Creations<I, T> created() {
        return created;
    }

    @Override
    public Modifications<I, T> modified() {
        return modified;
    }

    @Override
    public Deletions<I, T> deleted() {
        return deleted;
    }

    /**
     * {@return a read-only view backed by the three change indexes}
     * Keeping this view also keeps the corresponding items reachable.
     */
    @Override
    public Difference<I> identifiers() {
        return new Identifiers<>(created.identifiers(), modified.identifiers(), deleted.identifiers());
    }

    /**
     * Compares creations, modifications and deletions by identifier using
     * the full change records. A custom comparison predicate only selects
     * which changes to record and is never invoked here.
     *
     * @param obj the object to compare with this difference
     * @return true if it is a map difference with the same changes in each group
     */
    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof MapDiff<?, ?> other
            && created.equals(other.created)
            && modified.equals(other.modified)
            && deleted.equals(other.deleted);
    }

    /**
     * {@return a hash code based on the three order-independent group hashes}
     */
    @Override
    public int hashCode() {
        return Objects.hash(created, modified, deleted);
    }

    /**
     * {@return the change counts by group, without identifiers or item values}
     */
    @Override
    public String toString() {
        return "MapDiff[created=" + created.size() + ", modified=" + modified.size()
            + ", deleted=" + deleted.size() + "]";
    }

    private record Identifiers<I>(Set<I> created, Set<I> modified, Set<I> deleted) implements Difference<I> {
    }
}
