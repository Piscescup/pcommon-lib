package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.collect.SetUtils;
import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.diff.patch.SetPatch;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import static java.util.Objects.requireNonNull;

/**
 * Immutable shallow snapshot of changes in {@link Set} membership, including
 * {@code null} elements.
 *
 * <p>Because set membership cannot express in-place modifications,
 * {@link #modified()} always returns an empty unmodifiable set. Use
 * {@link CollectionDiff#byKey(Iterable, Iterable, java.util.function.Function)}
 * when items should be matched by a separate identifier and compared for
 * modifications.
 *
 * <p>{@link #created()} follows the new set's encounter order and
 * {@link #deleted()} follows the original set's encounter order. Both returned
 * sets are unmodifiable and share their elements with the input sets.
 * {@link #equals(Object)} and {@link #hashCode()} compare the created and
 * deleted sets independently of encounter order, while {@link #toString()}
 * reports only the counts without element values.
 *
 * <p>Instances are thread-safe as long as their elements are not concurrently
 * mutated. Keep elements' equality and hash codes stable while using a
 * {@code SetDiff} in a hash-based collection.
 *
 * <pre>{@code
 * SetDiff<String> diff = SetDiff.between(Set.of("a", "b"), Set.of("b", "c"));
 * diff.created();           // ["c"]
 * diff.deleted();           // ["a"]
 * diff.reverse().created(); // ["a"]
 * }</pre>
 *
 * @param <T> the element type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see CollectionDiff
 * @since 1.0.0
 */
public final class SetDiff<T> implements Difference<T> {
    private static final Set<?> EMPTY = Collections.unmodifiableSet(Collections.emptySet());

    private final Set<T> created;
    private final Set<T> deleted;

    private SetDiff(Set<T> created, Set<T> deleted) {
        this.created = created;
        this.deleted = deleted;
    }

    /**
     * Compares the two sets using element equality, preserving the encounter
     * order of the side on which each element occurs.
     *
     * @param before the original set
     * @param after  the new set
     * @param <T>    the element type
     * @return the unmodifiable membership changes
     * @throws NullPointerException if either set is null
     */
    public static <T> SetDiff<T> between(Set<? extends T> before, Set<? extends T> after) {
        requireNonNull(before, "before");
        requireNonNull(after, "after");
        return new SetDiff<>(SetUtils.difference(after, before), SetUtils.difference(before, after));
    }

    /**
     * {@return a difference with additions and removals exchanged}
     */
    public SetDiff<T> reverse() {
        return new SetDiff<>(deleted, created);
    }

    /**
     * Captures these membership changes as a reversible patch.
     *
     * @return a patch that checks affected elements before applying changes
     * @since 1.0.0
     */
    public SetPatch<T> toPatch() {
        return SetPatch.from(this);
    }

    /**
     * Retains changes in encounter order, testing additions before removals.
     *
     * @param predicate the elements to retain, including any null elements
     * @return the selected membership changes
     * @throws NullPointerException if the predicate is null
     */
    public SetDiff<T> filter(Predicate<? super T> predicate) {
        requireNonNull(predicate, "predicate");
        return new SetDiff<>(select(created, predicate), select(deleted, predicate));
    }

    private static <T> Set<T> select(Set<T> elements, Predicate<? super T> predicate) {
        var selected = new LinkedHashSet<T>();
        for (T element : elements) {
            if (predicate.test(element)) selected.add(element);
        }
        return Collections.unmodifiableSet(selected);
    }

    /**
     * {@return elements found only in the new set}
     */
    @Override
    public Set<T> created() {
        return created;
    }

    /**
     * {@return an empty set}
     */
    @Override
    @SuppressWarnings("unchecked") // The shared set is permanently empty.
    public Set<T> modified() {
        return (Set<T>) EMPTY;
    }

    /**
     * {@return elements found only in the original set}
     */
    @Override
    public Set<T> deleted() {
        return deleted;
    }

    /**
     * Compares additions and removals separately using {@link Set#equals(Object)}.
     *
     * @param obj the object to compare with this difference
     * @return true if it is a set difference with the same additions and removals
     */
    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof SetDiff<?> other
            && created.equals(other.created) && deleted.equals(other.deleted);
    }

    /**
     * {@return a hash code based on the created and deleted sets}
     */
    @Override
    public int hashCode() {
        return Objects.hash(created, deleted);
    }

    /**
     * {@return the counts of additions and removals without their elements}
     */
    @Override
    public String toString() {
        return "SetDiff[created=" + created.size() + ", deleted=" + deleted.size() + "]";
    }
}
