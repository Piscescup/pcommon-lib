package io.github.piscescup.pcommon.collect;

import io.github.piscescup.pcommon.lang.pair.Pair;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Operations on ordered lists. Each returned list, including each partition,
 * is an unmodifiable shallow snapshot. Changes to an input list do not affect
 * the result, but the elements themselves are shared.
 *
 * <p>Input lists and callbacks must be non-null. Elements may be null unless
 * stated otherwise. Callbacks receive null elements unchanged.</p>
 *
 * <pre>{@code
 * ListUtils.partition(List.of(1, 2, 3), 2);                  // [[1, 2], [3]]
 * ListUtils.zip(List.of(1, 2), List.of(3, 4), Integer::sum); // [4, 6]
 * ListUtils.rotate(List.of("a", "b", "c"), 1);             // [c, a, b]
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ListUtils {
    private ListUtils() {
    }

    /**
     * Partitions a single traversal into matches on the left and nonmatches
     * on the right. Each side retains encounter order, duplicates and nulls.
     *
     * <pre>{@code
     * var groups = ListUtils.partitionBy(List.of(1, 2, 3), n -> n % 2 == 0);
     * // left [2], right [1, 3]
     * }</pre>
     *
     * @param elements  the source elements
     * @param predicate the selection rule, called once per element
     * @param <T>       the element type
     * @return an immutable pair of unmodifiable list snapshots
     * @throws NullPointerException if either argument is null
     * @since 1.0.0
     */
    public static <T> Pair<List<T>, List<T>> partitionBy(Iterable<? extends T> elements,
                                                         Predicate<? super T> predicate) {
        requireNonNull(elements, "elements");
        requireNonNull(predicate, "predicate");
        var matches = new ArrayList<T>();
        var others = new ArrayList<T>();
        for (T element : elements) (predicate.test(element) ? matches : others).add(element);
        return Pair.of(Collections.unmodifiableList(matches), Collections.unmodifiableList(others));
    }

    /**
     * Returns all selections of {@code k} distinct positions in lexicographic
     * index order. Equal values at different positions remain distinct choices.
     * Choosing zero elements yields one empty list.
     *
     * <p>The input is copied once. Each selection is constructed only when
     * requested and does not require enumerating earlier selections.
     *
     * @param list the source list, possibly containing nulls
     * @param k    the number of positions per selection
     * @param <T>  the element type
     * @return an unmodifiable lazy list of unmodifiable selections
     * @throws IllegalArgumentException if k is outside zero through the list size
     *                                  or the result count exceeds {@link Integer#MAX_VALUE}
     * @since 1.0.0
     */
    public static <T> List<List<T>> combinations(List<? extends T> list, int k) {
        int n = requireNonNull(list, "list").size();
        if (k < 0 || k > n) throw new IllegalArgumentException("Invalid combination size");
        if (k == 0) return List.of(List.of());
        int count = binomial(n, k);
        var source = new ArrayList<T>(list);
        return Collections.unmodifiableList(new AbstractList<>() {
            @Override
            public int size() {
                return count;
            }

            @Override
            public List<T> get(int index) {
                int rank = Objects.checkIndex(index, count);
                var result = new ArrayList<T>(k);
                int start = 0;
                for (int slots = k; slots > 0; slots--) {
                    // All choices starting at or beyond p form a suffix
                    // of C(n - p, slots) combinations.
                    int total = binomial(n - start, slots);
                    int low = start;
                    int high = n - slots;
                    while (low < high) {
                        int mid = low + (high - low + 1) / 2;
                        if (total - binomial(n - mid, slots) <= rank) low = mid;
                        else high = mid - 1;
                    }
                    rank -= total - binomial(n - low, slots);
                    result.add(source.get(low));
                    start = low + 1;
                }
                return Collections.unmodifiableList(result);
            }
        });
    }

    private static int binomial(int n, int k) {
        long count = 1;
        int factors = Math.min(k, n - k);
        for (int i = 1; i <= factors; i++) {
            count = count * (n - i + 1) / i;
            if (count > Integer.MAX_VALUE) throw new IllegalArgumentException("Too many combinations for a list");
        }
        return (int) count;
    }

    /**
     * Returns all permutations in lexicographic order of original indices.
     * Repeated values retain their multiplicity. The empty input has one
     * permutation, the empty list.
     *
     * <p>Each lookup selects a position using factorial block sizes. The
     * input snapshot is shared, and earlier permutations are never generated.
     *
     * @param list the source list, possibly containing nulls
     * @param <T>  the element type
     * @return an unmodifiable lazy list of unmodifiable permutations
     * @throws IllegalArgumentException if the input has more than twelve elements
     * @since 1.0.0
     */
    public static <T> List<List<T>> permutations(List<? extends T> list) {
        int n = requireNonNull(list, "list").size();
        if (n > 12) throw new IllegalArgumentException("Too many permutations for a list");
        var source = new ArrayList<T>(list);
        int[] factorial = new int[n + 1];
        factorial[0] = 1;
        for (int i = 1; i <= n; i++) factorial[i] = factorial[i - 1] * i;
        return Collections.unmodifiableList(new AbstractList<>() {
            @Override
            public int size() {
                return factorial[n];
            }

            @Override
            public List<T> get(int index) {
                int rank = Objects.checkIndex(index, size());
                var remaining = new ArrayList<>(source);
                var result = new ArrayList<T>(n);
                for (int i = n - 1; i >= 0; i--) {
                    result.add(remaining.remove(rank / factorial[i]));
                    rank %= factorial[i];
                }
                return Collections.unmodifiableList(result);
            }
        });
    }

    /**
     * Splits a list into consecutive batches. Only the last batch may be
     * shorter than the requested size. An empty list produces no batches.
     *
     * @param list      the source list
     * @param batchSize the maximum number of elements per batch
     * @param <T>       the element type
     * @return the batches in encounter order
     * @throws NullPointerException     if the list is null
     * @throws IllegalArgumentException if the batch size is not positive
     */
    public static <T> List<List<T>> partition(List<? extends T> list, int batchSize) {
        requireNonNull(list, "list");
        if (batchSize <= 0) throw new IllegalArgumentException("Batch size must be positive");

        int remaining = list.size();
        List<List<T>> batches = new ArrayList<>(Math.ceilDiv(remaining, batchSize));
        var elements = list.iterator();
        while (remaining > 0) {
            int size = Math.min(remaining, batchSize);
            List<T> batch = new ArrayList<>(size);
            for (int i = 0; i < size; i++) batch.add(elements.next());
            batches.add(Collections.unmodifiableList(batch));
            remaining -= size;
        }
        return Collections.unmodifiableList(batches);
    }

    /**
     * Pairs elements at matching positions, stopping at the shorter list.
     *
     * @param left  the left elements
     * @param right the right elements
     * @param <L>   the left element type
     * @param <R>   the right element type
     * @return the immutable pairs in encounter order
     * @throws NullPointerException if either list is null
     */
    public static <L, R> List<Pair<L, R>> zip(List<? extends L> left, List<? extends R> right) {
        return zip(left, right, Pair::of);
    }

    /**
     * Combines elements at matching positions, stopping at the shorter list.
     * The mapper runs once per matching position and may return null.
     *
     * @param left   the left elements
     * @param right  the right elements
     * @param mapper the function combining each left and right element
     * @param <L>    the left element type
     * @param <R>    the right element type
     * @param <T>    the result element type
     * @return the mapped values in encounter order
     * @throws NullPointerException if either list or the mapper is null
     */
    public static <L, R, T> List<T> zip(
        List<? extends L> left,
        List<? extends R> right,
        BiFunction<? super L, ? super R, ? extends T> mapper
    ) {
        requireNonNull(left, "left");
        requireNonNull(right, "right");
        requireNonNull(mapper, "mapper");
        List<T> result = new ArrayList<>(Math.min(left.size(), right.size()));
        var leftElements = left.iterator();
        var rightElements = right.iterator();
        while (leftElements.hasNext() && rightElements.hasNext()) {
            result.add(mapper.apply(leftElements.next(), rightElements.next()));
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Pairs all elements at matching positions in two equal-length lists.
     *
     * @param left  the left elements
     * @param right the right elements
     * @param <L>   the left element type
     * @param <R>   the right element type
     * @return the immutable pairs in encounter order
     * @throws NullPointerException     if either list is null
     * @throws IllegalArgumentException if the lists have different sizes
     */
    public static <L, R> List<Pair<L, R>> zipStrict(List<? extends L> left, List<? extends R> right) {
        return zipStrict(left, right, Pair::of);
    }

    /**
     * Rejects null arguments before checking that the lists have equal sizes.
     * The mapper is invoked once at each position and may return null.
     *
     * @param left   the left elements
     * @param right  the right elements
     * @param mapper the function combining each left and right element
     * @param <L>    the left element type
     * @param <R>    the right element type
     * @param <T>    the result element type
     * @return the mapped values in encounter order
     * @throws NullPointerException     if either list or the mapper is null
     * @throws IllegalArgumentException if the lists have different sizes
     */
    public static <L, R, T> List<T> zipStrict(
        List<? extends L> left,
        List<? extends R> right,
        BiFunction<? super L, ? super R, ? extends T> mapper
    ) {
        requireNonNull(left, "left");
        requireNonNull(right, "right");
        requireNonNull(mapper, "mapper");
        if (left.size() != right.size()) throw new IllegalArgumentException("Lists must have the same size");
        return zip(left, right, mapper);
    }

    /**
     * Pairs elements through the end of the longer list. Fill values occupy
     * missing positions only. Existing null elements are preserved.
     *
     * @param left      the left elements
     * @param right     the right elements
     * @param leftFill  the value used after the left list ends, possibly null
     * @param rightFill the value used after the right list ends, possibly null
     * @param <L>       the left element type
     * @param <R>       the right element type
     * @return the immutable pairs in encounter order
     * @throws NullPointerException if either list is null
     */
    public static <L, R> List<Pair<L, R>> zipLongest(
        List<? extends L> left, List<? extends R> right, L leftFill, R rightFill
    ) {
        requireNonNull(left, "left");
        requireNonNull(right, "right");
        List<Pair<L, R>> result = new ArrayList<>(Math.max(left.size(), right.size()));
        var leftElements = left.iterator();
        var rightElements = right.iterator();
        while (leftElements.hasNext() || rightElements.hasNext()) {
            L leftValue = leftElements.hasNext() ? leftElements.next() : leftFill;
            R rightValue = rightElements.hasNext() ? rightElements.next() : rightFill;
            result.add(Pair.of(leftValue, rightValue));
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Separates the left and right components of each pair into two lists.
     * Either component of a pair may be null.
     *
     * @param pairs the source pairs
     * @param <L>   the left element type
     * @param <R>   the right element type
     * @return an immutable pair of the left and right lists in encounter order
     * @throws NullPointerException if the list or any pair is null
     */
    public static <L, R> Pair<List<L>, List<R>> unzip(List<? extends Pair<? extends L, ? extends R>> pairs) {
        requireNonNull(pairs, "pairs");
        List<L> left = new ArrayList<>(pairs.size());
        List<R> right = new ArrayList<>(pairs.size());
        for (var pair : pairs) {
            requireNonNull(pair, "pair");
            left.add(pair.getLeft());
            right.add(pair.getRight());
        }
        return Pair.of(Collections.unmodifiableList(left), Collections.unmodifiableList(right));
    }

    /**
     * Keeps the first element for each distinct key. The extractor runs once
     * per element. Multiple null keys form a single group.
     *
     * @param list         the source list
     * @param keyExtractor the function producing a key for each element
     * @param <T>          the element type
     * @param <K>          the key type
     * @return the first elements in encounter order
     * @throws NullPointerException if the list or key extractor is null
     */
    public static <T, K> List<T> distinctBy(
        List<? extends T> list, Function<? super T, ? extends K> keyExtractor
    ) {
        requireNonNull(list, "list");
        requireNonNull(keyExtractor, "keyExtractor");
        var seen = new HashSet<K>();
        List<T> result = new ArrayList<>();
        for (T element : list) {
            if (seen.add(keyExtractor.apply(element))) result.add(element);
        }
        return Collections.unmodifiableList(result);
    }

    /**
     * Rotates a copy of a list, wrapping elements around either end.
     * Rotating an empty list always produces an empty list.
     *
     * @param list     the source list
     * @param distance the number of positions to shift, positive for right and negative for left
     * @param <T>      the element type
     * @return the rotated list
     * @throws NullPointerException if the list is null
     */
    public static <T> List<T> rotate(List<? extends T> list, int distance) {
        requireNonNull(list, "list");
        List<T> result = new ArrayList<>(list);
        Collections.rotate(result, distance);
        return Collections.unmodifiableList(result);
    }

    /**
     * Copies the elements in the half-open range {@code [fromIndex, toIndex)}.
     * Equal endpoints produce an empty list.
     *
     * @param list      the source list
     * @param fromIndex the inclusive start index
     * @param toIndex   the exclusive end index
     * @param <T>       the element type
     * @return the selected elements in encounter order
     * @throws NullPointerException      if the list is null
     * @throws IndexOutOfBoundsException if {@code fromIndex < 0}, {@code fromIndex > toIndex}
     *                                   or {@code toIndex > list.size()}
     */
    public static <T> List<T> slice(List<? extends T> list, int fromIndex, int toIndex) {
        requireNonNull(list, "list");
        Objects.checkFromToIndex(fromIndex, toIndex, list.size());
        return Collections.unmodifiableList(new ArrayList<>(list.subList(fromIndex, toIndex)));
    }
}
