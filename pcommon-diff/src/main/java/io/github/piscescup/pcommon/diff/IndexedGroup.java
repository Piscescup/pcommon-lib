package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.collect.MapUtils;
import io.github.piscescup.pcommon.diff.change.Change;
import io.github.piscescup.pcommon.diff.change.Creation;
import io.github.piscescup.pcommon.diff.change.Deletion;
import io.github.piscescup.pcommon.diff.change.Modification;
import io.github.piscescup.pcommon.diff.group.ChangeGroup;
import io.github.piscescup.pcommon.diff.group.Creations;
import io.github.piscescup.pcommon.diff.group.Deletions;
import io.github.piscescup.pcommon.diff.group.Modifications;

import java.util.*;
import java.util.function.Predicate;

/**
 * Owns an ordered index and preserves the concrete group type when filtering.
 *
 * @param <I> the identifier type
 * @param <C> the change type
 * @param <G> the group type returned by filtering
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
abstract class IndexedGroup<I, C extends Change<I, ?>, G extends ChangeGroup<I, C>>
    extends AbstractCollection<C> implements ChangeGroup<I, C> {
    final Map<I, C> changes;

    private IndexedGroup(Map<I, C> changes) {
        this.changes = Collections.unmodifiableMap(changes);
    }

    abstract G withChanges(Map<I, C> selected);

    @Override
    public final G filter(Predicate<? super C> predicate) {
        return withChanges(MapUtils.filterValues(changes, predicate));
    }

    @Override
    public final G filterIdentifiers(Predicate<? super I> predicate) {
        return withChanges(MapUtils.filterKeys(changes, predicate));
    }

    @Override
    public Set<I> identifiers() {
        return changes.keySet();
    }

    @Override
    public Optional<C> find(I identifier) {
        return Optional.ofNullable(changes.get(identifier));
    }

    @Override
    public boolean contains(Object candidate) {
        return candidate instanceof Change<?, ?> change && change.equals(changes.get(change.identifier()));
    }

    @Override
    public int size() {
        return changes.size();
    }

    @Override
    public Iterator<C> iterator() {
        return changes.values().iterator();
    }

    @Override
    public Spliterator<C> spliterator() {
        return changes.values().spliterator();
    }

    /**
     * Compares the full index within one kind of group. Empty groups of
     * different kinds remain distinct.
     *
     * @param obj the object to compare with this group
     * @return true if the group kind and indexed changes match in any order
     */
    @Override
    public final boolean equals(Object obj) {
        return this == obj || obj instanceof IndexedGroup<?, ?, ?> other
            && getClass() == other.getClass() && changes.equals(other.changes);
    }

    /**
     * {@return a hash code based on the group kind and the unordered change index}
     */
    @Override
    public final int hashCode() {
        return 31 * getClass().hashCode() + changes.hashCode();
    }

    // AbstractCollection permits no-op mutations, for example clear() on an empty group.
    @Override
    public boolean add(C change) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean addAll(Collection<? extends C> items) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean remove(Object item) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeAll(Collection<?> items) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean retainAll(Collection<?> items) {
        throw new UnsupportedOperationException();
    }

    @Override
    public boolean removeIf(Predicate<? super C> filter) {
        throw new UnsupportedOperationException();
    }

    @Override
    public void clear() {
        throw new UnsupportedOperationException();
    }

    static final class Created<I, T> extends IndexedGroup<I, Creation<I, T>, Creations<I, T>>
        implements Creations<I, T> {
        private final Map<I, T> items;

        Created(Map<I, Creation<I, T>> changes) {
            this(changes, MapUtils.mapValues(changes, Creation::item));
        }

        private Created(Map<I, Creation<I, T>> changes, Map<I, T> items) {
            super(changes);
            this.items = items;
        }

        @Override
        Creations<I, T> withChanges(Map<I, Creation<I, T>> selected) {
            return new Created<>(selected);
        }

        @Override
        public Deletions<I, T> reverse() {
            return new Deleted<>(MapUtils.mapValues(changes, Creation::reverse), items);
        }

        @Override
        public Map<I, T> asMap() {
            return items;
        }

        @Override
        public Collection<T> items() {
            return items.values();
        }

        @Override
        public String toString() {
            return "Creations[size=" + size() + "]";
        }
    }

    static final class Deleted<I, T> extends IndexedGroup<I, Deletion<I, T>, Deletions<I, T>>
        implements Deletions<I, T> {
        private final Map<I, T> items;

        Deleted(Map<I, Deletion<I, T>> changes) {
            this(changes, MapUtils.mapValues(changes, Deletion::item));
        }

        private Deleted(Map<I, Deletion<I, T>> changes, Map<I, T> items) {
            super(changes);
            this.items = items;
        }

        @Override
        Deletions<I, T> withChanges(Map<I, Deletion<I, T>> selected) {
            return new Deleted<>(selected);
        }

        @Override
        public Creations<I, T> reverse() {
            return new Created<>(MapUtils.mapValues(changes, Deletion::reverse), items);
        }

        @Override
        public Map<I, T> asMap() {
            return items;
        }

        @Override
        public Collection<T> items() {
            return items.values();
        }

        @Override
        public String toString() {
            return "Deletions[size=" + size() + "]";
        }
    }

    static final class Modified<I, T> extends IndexedGroup<I, Modification<I, T>, Modifications<I, T>>
        implements Modifications<I, T> {
        private final Map<I, T> before;
        private final Map<I, T> after;

        Modified(Map<I, Modification<I, T>> changes) {
            this(changes, MapUtils.mapValues(changes, Modification::before),
                MapUtils.mapValues(changes, Modification::after));
        }

        private Modified(Map<I, Modification<I, T>> changes, Map<I, T> before, Map<I, T> after) {
            super(changes);
            this.before = before;
            this.after = after;
        }

        @Override
        Modifications<I, T> withChanges(Map<I, Modification<I, T>> selected) {
            return new Modified<>(selected);
        }

        @Override
        public Modifications<I, T> reverse() {
            return new Modified<>(MapUtils.mapValues(changes, Modification::reverse), after, before);
        }

        @Override
        public Map<I, T> beforeMap() {
            return before;
        }

        @Override
        public Map<I, T> afterMap() {
            return after;
        }

        @Override
        public Collection<T> beforeItems() {
            return before.values();
        }

        @Override
        public Collection<T> afterItems() {
            return after.values();
        }

        @Override
        public String toString() {
            return "Modifications[size=" + size() + "]";
        }
    }
}
