package io.github.piscescup.pcommon.stream;

import io.github.piscescup.pcommon.lang.pair.Pair;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.function.Function;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Collectors for ranking, counting and grouping elements in sequential or
 * parallel streams. Results are unmodifiable shallow snapshots, including
 * the lists inside grouped maps. Ordered streams retain encounter order
 * among ties and within groups.
 *
 * <pre>{@code
 * var words = List.of("red", "blue", "red");
 * words.stream().collect(MoreCollectors.topK(2));                       // [red, red]
 * words.stream().collect(MoreCollectors.frequencies());                 // {red=2, blue=1}
 * words.stream().collect(MoreCollectors.toListMultimap(String::length)); // {3=[red, red], 4=[blue]}
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MoreCollectors {
    private MoreCollectors() {}

    /**
     * Selects the greatest elements in descending natural order. Duplicates
     * count separately and ties favor earlier elements.
     *
     * @param k the maximum result size, possibly zero
     * @param <T> the comparable element type
     * @return a collector producing up to {@code k} elements
     * @throws IllegalArgumentException if {@code k} is negative
     * @throws NullPointerException if the stream contains a null element
     */
    public static <T extends Comparable<? super T>> Collector<T, ?, List<T>> topK(int k) {
        return nonNull(topK(k, Comparator.<T>naturalOrder()));
    }

    /**
     * Selects the greatest elements according to the comparator, greatest
     * first. Ties retain encounter order, including at the cutoff. Each
     * partial result holds at most {@code k} elements.
     *
     * <pre>{@code
     * Stream.of("aa", "b", "cc", "ddd")
     *     .collect(MoreCollectors.topK(2, Comparator.comparingInt(String::length))); // [ddd, aa]
     * }</pre>
     *
     * @param k the maximum result size, possibly zero
     * @param comparator the ordering, which may support null elements
     * @param <T> the element type
     * @return a collector producing up to {@code k} elements in descending order
     * @throws IllegalArgumentException if {@code k} is negative
     * @throws NullPointerException if the comparator is null
     */
    public static <T> Collector<T, ?, List<T>> topK(int k, Comparator<? super T> comparator) {
        return ranked(k, requireNonNull(comparator, "comparator").reversed());
    }

    /**
     * Selects the least elements in ascending natural order. Duplicates
     * count separately and ties favor earlier elements.
     *
     * @param k the maximum result size, possibly zero
     * @param <T> the comparable element type
     * @return a collector producing up to {@code k} elements
     * @throws IllegalArgumentException if {@code k} is negative
     * @throws NullPointerException if the stream contains a null element
     */
    public static <T extends Comparable<? super T>> Collector<T, ?, List<T>> bottomK(int k) {
        return nonNull(bottomK(k, Comparator.<T>naturalOrder()));
    }

    /**
     * Selects the least elements according to the comparator, least first.
     * Ties retain encounter order, including at the cutoff. Each partial
     * result holds at most {@code k} elements.
     *
     * @param k the maximum result size, possibly zero
     * @param comparator the ordering, which may support null elements
     * @param <T> the element type
     * @return a collector producing up to {@code k} elements in ascending order
     * @throws IllegalArgumentException if {@code k} is negative
     * @throws NullPointerException if the comparator is null
     */
    public static <T> Collector<T, ?, List<T>> bottomK(int k, Comparator<? super T> comparator) {
        return ranked(k, requireNonNull(comparator, "comparator"));
    }

    private record Ranked<T>(T value, long position) {}

    private static <T> Collector<T, ?, List<T>> ranked(int k, Comparator<? super T> order) {
        if (k < 0) throw new IllegalArgumentException("k must be non-negative");
        Comparator<Ranked<T>> bestFirst = Comparator.<Ranked<T>, T>comparing(Ranked::value, order)
            .thenComparingLong(Ranked::position);

        class Ranking {
            private final PriorityQueue<Ranked<T>> heap = new PriorityQueue<>(bestFirst.reversed());
            private long count;

            void add(T value) {
                if (k > 0) retain(new Ranked<>(value, count++));
            }

            void retain(Ranked<T> item) {
                if (heap.size() == k) {
                    if (bestFirst.compare(item, heap.element()) >= 0) return;
                    heap.remove();
                }
                heap.add(item);
            }

            Ranking combine(Ranking right) {
                // Heap iteration is unordered. Shift each original position by the entire left prefix.
                for (var item : right.heap) retain(new Ranked<>(item.value(), count + item.position()));
                count += right.count;
                return this;
            }

            List<T> finish() {
                return heap.stream().sorted(bestFirst).map(Ranked::value).toList();
            }
        }
        return Collector.of(Ranking::new, Ranking::add, Ranking::combine, Ranking::finish);
    }

    /**
     * Counts equal elements, including null, in order of first occurrence.
     *
     * @param <T> the element type
     * @return a collector mapping each distinct element to its count
     */
    public static <T> Collector<T, ?, Map<T, Long>> frequencies() {
        return Collectors.collectingAndThen(
            Collectors.toMap(Function.identity(), element -> 1L, Long::sum, LinkedHashMap::new),
            Collections::unmodifiableMap
        );
    }

    /**
     * Finds the first minimum and first maximum in natural order in one pass.
     *
     * @param <T> the comparable element type
     * @return a collector producing the minimum and maximum, or an empty optional for an empty stream
     * @throws NullPointerException if the stream contains a null element
     */
    public static <T extends Comparable<? super T>> Collector<T, ?, Optional<Pair<T, T>>> minMax() {
        return nonNull(minMax(Comparator.<T>naturalOrder()));
    }

    /**
     * Finds both extrema in one pass. If several elements compare equally
     * at either extreme, the first one is retained.
     *
     * <pre>{@code
     * var bounds = Stream.of("a", "bbb", "cc")
     *     .collect(MoreCollectors.minMax(Comparator.comparingInt(String::length)));
     * bounds.orElseThrow().getRight(); // "bbb"
     * }</pre>
     *
     * @param comparator the ordering, which may support null elements
     * @param <T> the element type
     * @return a collector producing the minimum and maximum, or an empty optional for an empty stream
     * @throws NullPointerException if the comparator is null
     */
    public static <T> Collector<T, ?, Optional<Pair<T, T>>> minMax(Comparator<? super T> comparator) {
        requireNonNull(comparator, "comparator");
        class Bounds {
            private boolean present;
            private T min;
            private T max;

            void add(T value) {
                if (!present) {
                    min = max = value;
                    present = true;
                } else if (comparator.compare(value, min) < 0) {
                    min = value;
                } else if (comparator.compare(value, max) > 0) {
                    max = value;
                }
            }

            Bounds combine(Bounds right) {
                if (right.present) {
                    add(right.min);
                    add(right.max);
                }
                return this;
            }

            Optional<Pair<T, T>> finish() {
                return present ? Optional.of(Pair.of(min, max)) : Optional.empty();
            }
        }
        return Collector.of(Bounds::new, Bounds::add, Bounds::combine, Bounds::finish);
    }

    private static <T, R> Collector<T, ?, R> nonNull(Collector<T, ?, R> collector) {
        return Collectors.mapping(element -> requireNonNull(element, "element"), collector);
    }

    /**
     * Requires exactly one stream element, which may be null.
     *
     * @param <T> the element type
     * @return a collector producing the sole element
     * @throws NoSuchElementException if the stream is empty
     * @throws IllegalArgumentException if the stream contains more than one element
     */
    public static <T> Collector<T, ?, T> onlyElement() {
        class Single {
            private boolean present;
            private T value;

            void add(T element) {
                if (present) throw new IllegalArgumentException("Expected one element but found multiple");
                present = true;
                value = element;
            }

            Single combine(Single right) {
                if (right.present) add(right.value);
                return this;
            }

            T finish() {
                if (!present) throw new NoSuchElementException("Expected one element but found none");
                return value;
            }
        }
        return Collector.of(Single::new, Single::add, Single::combine, Single::finish);
    }

    /**
     * Groups elements by key in encounter order. Null elements are passed
     * to the extractor unchanged and null keys form a single group.
     *
     * @param keyExtractor the function producing a key for each element
     * @param <T> the element type
     * @param <K> the key type
     * @return a collector mapping each key to its elements in order of first key occurrence
     * @throws NullPointerException if the key extractor is null
     */
    public static <T, K> Collector<T, ?, Map<K, List<T>>> toListMultimap(
        Function<? super T, ? extends K> keyExtractor
    ) {
        return toListMultimap(keyExtractor, Function.identity());
    }

    /**
     * Groups mapped values by key. Keys follow their first occurrence and
     * values retain encounter order and duplicates. Both functions receive
     * null elements unchanged and may return null.
     *
     * <pre>{@code
     * Stream.of("to", "red", "go")
     *     .collect(MoreCollectors.toListMultimap(String::length, s -> s.charAt(0)));
     * // {2=[t, g], 3=[r]}
     * }</pre>
     *
     * @param keyExtractor the function producing a key for each element
     * @param valueMapper the function producing a value for each element
     * @param <T> the element type
     * @param <K> the key type
     * @param <V> the value type
     * @return a collector mapping each key to an unmodifiable list of values
     * @throws NullPointerException if either function is null
     */
    public static <T, K, V> Collector<T, ?, Map<K, List<V>>> toListMultimap(
        Function<? super T, ? extends K> keyExtractor, Function<? super T, ? extends V> valueMapper
    ) {
        requireNonNull(keyExtractor, "keyExtractor");
        requireNonNull(valueMapper, "valueMapper");
        return Collector.of(
            LinkedHashMap<K, List<V>>::new,
            (map, element) -> map.computeIfAbsent(keyExtractor.apply(element), key -> new ArrayList<>())
                .add(valueMapper.apply(element)),
            (left, right) -> {
                right.forEach((key, values) -> left.merge(key, values, (first, second) -> {
                    first.addAll(second);
                    return first;
                }));
                return left;
            },
            map -> {
                map.replaceAll((key, values) -> Collections.unmodifiableList(values));
                return Collections.unmodifiableMap(map);
            }
        );
    }
}
