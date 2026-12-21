package io.github.piscescup.pcommon.collect;

import java.util.*;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Combines sets using element equality and hash codes. Results are unmodifiable
 * snapshots and may include null. Elements from the left set come first,
 * followed by any remaining elements from the right set in encounter order.
 *
 * <pre>{@code
 * var left = Set.of(1, 2);
 * var right = Set.of(2, 3);
 * SetUtils.intersection(left, right);        // [2]
 * SetUtils.symmetricDifference(left, right); // [1, 3]
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class SetUtils {
    private SetUtils() {
    }

    /**
     * Combines two sets, keeping the first occurrence of each element.
     *
     * @param left  the first set
     * @param right the second set
     * @param <T>   the element type
     * @return the elements present in either set
     * @throws NullPointerException if either set is null
     */
    public static <T> Set<T> union(Set<? extends T> left, Set<? extends T> right) {
        requireNonNull(left, "left");
        requireNonNull(right, "right");
        Set<T> result = new LinkedHashSet<>(left);
        result.addAll(right);
        return Collections.unmodifiableSet(result);
    }

    /**
     * Selects the elements of the first set that also occur in the second.
     *
     * @param left  the elements to select from
     * @param right the elements to retain
     * @param <T>   the element type of the first set
     * @return the common elements in the order of the first set
     * @throws NullPointerException if either set is null
     */
    public static <T> Set<T> intersection(Set<? extends T> left, Set<?> right) {
        requireNonNull(left, "left");
        requireNonNull(right, "right");
        Set<T> result = new LinkedHashSet<>(left);
        if (right instanceof PowerSet<?>) {
            result.removeIf(element -> !right.contains(element));
        } else {
            // Preserve element equality even when the right set uses a different equivalence.
            result.removeAll(difference(result, right));
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * Excludes elements of the second set from the first.
     *
     * @param left  the elements to select from
     * @param right the elements to exclude
     * @param <T>   the element type of the first set
     * @return the elements unique to the first set, in its encounter order
     * @throws NullPointerException if either set is null
     */
    public static <T> Set<T> difference(Set<? extends T> left, Set<?> right) {
        requireNonNull(left, "left");
        requireNonNull(right, "right");
        Set<T> result = new LinkedHashSet<>(left);
        if (right instanceof PowerSet<?>) {
            result.removeIf(right::contains);
        } else if (!result.isEmpty()) {
            // Arbitrary sets may use identity or comparator equality in contains().
            for (Object element : right) {
                result.remove(element);
                if (result.isEmpty()) break;
            }
        }
        return Collections.unmodifiableSet(result);
    }

    /**
     * Keeps elements occurring in exactly one of the two sets.
     *
     * @param left  the first set
     * @param right the second set
     * @param <T>   the element type
     * @return the elements unique to the first set followed by those unique to the second
     * @throws NullPointerException if either set is null
     */
    public static <T> Set<T> symmetricDifference(Set<? extends T> left, Set<? extends T> right) {
        requireNonNull(left, "left");
        requireNonNull(right, "right");
        Set<T> result = new LinkedHashSet<>(left);
        Set<T> remaining = new LinkedHashSet<>(right);
        result.removeIf(remaining::remove);
        result.addAll(remaining);
        return Collections.unmodifiableSet(result);
    }

    /**
     * Takes a snapshot of the input and generates its subsets on demand.
     * The empty subset comes first. Each successive input element doubles
     * the sequence by adding itself to each preceding subset in order.
     *
     * <p>A set of size {@code n} has {@code 2^n} subsets. The limit of
     * 30 elements keeps the exact subset count representable as an int.
     * When this view is the second argument to {@link #intersection} or
     * {@link #difference}, only the candidate subsets from the first argument
     * are tested for membership. Equality and containment between two
     * power sets compare their snapshots without generating any subsets.
     *
     * @param elements the set to snapshot
     * @param <T>      the element type
     * @return an unmodifiable set of unmodifiable subsets
     * @throws NullPointerException     if the input is null
     * @throws IllegalArgumentException if the input contains more than 30 elements
     */
    public static <T> Set<Set<T>> powerSet(Set<? extends T> elements) {
        requireNonNull(elements, "elements");
        if (elements.size() > 30) throw new IllegalArgumentException("A power set accepts at most 30 elements");
        return new PowerSet<>(elements);
    }

    private static final class PowerSet<T> extends AbstractSet<Set<T>> {
        private final Set<T> snapshot;

        private PowerSet(Set<? extends T> elements) {
            snapshot = new LinkedHashSet<>(elements);
        }

        @Override
        public int size() {
            return 1 << snapshot.size();
        }

        @Override
        public boolean contains(Object candidate) {
            if (!(candidate instanceof Set<?> subset) || subset.size() > snapshot.size()) return false;
            // Sets using identity or a custom comparator can contain equal elements.
            // Every generated subset has distinct elements under ordinary equality.
            var seen = HashSet.newHashSet(subset.size());
            for (var element : subset) {
                if (!snapshot.contains(element) || !seen.add(element)) return false;
            }
            return true;
        }

        @Override
        public boolean containsAll(Collection<?> candidates) {
            // AbstractSet.equals also calls containsAll after comparing sizes.
            if (candidates instanceof PowerSet<?> other) return snapshot.containsAll(other.snapshot);
            return super.containsAll(candidates);
        }

        @Override
        public int hashCode() {
            // Each element occurs in exactly half of the subsets.
            return snapshot.hashCode() * (size() / 2);
        }

        @Override
        public Iterator<Set<T>> iterator() {
            return IntStream.range(0, size()).mapToObj(this::subset).iterator();
        }

        @Override
        public Spliterator<Set<T>> spliterator() {
            return Spliterators.spliterator(this, Spliterator.DISTINCT | Spliterator.ORDERED);
        }

        private Set<T> subset(int mask) {
            Set<T> result = new LinkedHashSet<>();
            int bit = 1;
            for (T element : snapshot) {
                if ((mask & bit) != 0) result.add(element);
                bit <<= 1;
            }
            return Collections.unmodifiableSet(result);
        }

        // Reject even no-op mutations without traversing the power set.
        @Override
        public boolean add(Set<T> subset) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean remove(Object candidate) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean addAll(Collection<? extends Set<T>> subsets) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean removeAll(Collection<?> subsets) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean retainAll(Collection<?> subsets) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean removeIf(Predicate<? super Set<T>> filter) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void clear() {
            throw new UnsupportedOperationException();
        }
    }
}
