package io.github.piscescup.pcommon.stream;

import io.github.piscescup.pcommon.function.ObjLongToObjFunction;
import io.github.piscescup.pcommon.lang.pair.Pair;

import java.util.*;
import java.util.function.*;
import java.util.stream.Gatherer;
import java.util.stream.Stream;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Sequential gatherers for ordered streams. Each evaluation starts with fresh
 * state and processes elements in encounter order, even on parallel streams.
 * Null elements and keys are allowed. Callbacks receive nulls unchanged.
 *
 * <pre>{@code
 * Stream.of("red", "sky", "blue").gather(MoreGatherers.distinctBy(String::length))
 *         .toList(); // [red, blue]
 * Stream.of(2, 5, 9).gather(MoreGatherers.pairwise((a, b) -> b - a))
 *         .toList(); // [3, 4]
 * Stream.of("a", "b").gather(MoreGatherers.mapIndexed((i, s) -> i + ":" + s))
 *         .toList(); // [0:a, 1:b]
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MoreGatherers {
    private MoreGatherers() {
    }

    private static final class Previous<T> {
        boolean present;
        T value;

        void set(T value) {
            this.value = value;
            present = true;
        }
    }

    private static final class Index {
        long next;
    }

    /**
     * Emits only the first element for each distinct key. The gatherer retains
     * one key per distinct value for the duration of the evaluation.
     *
     * @param keyExtractor the function that computes each element's key
     * @param <T>          the element type
     * @param <K>          the key type
     * @return a gatherer that keeps the first occurrence of each key
     * @throws NullPointerException if the key extractor is null
     */
    public static <T, K> Gatherer<T, ?, T> distinctBy(Function<? super T, ? extends K> keyExtractor) {
        requireNonNull(keyExtractor, "keyExtractor");
        return Gatherer.ofSequential(HashSet<K>::new, (seen, element, downstream) ->
            !seen.add(keyExtractor.apply(element)) || downstream.push(element));
    }

    /**
     * Keeps the first element of each consecutive run of equal elements.
     * For example, {@code [a, a, b, a]} produces {@code [a, b, a]}.
     *
     * @param <T> the element type
     * @return a gatherer that skips adjacent duplicates
     */
    public static <T> Gatherer<T, ?, T> distinctUntilChanged() {
        return distinctUntilChanged(Function.identity());
    }

    /**
     * Keeps the first element of each run of equal keys. Only the preceding
     * key is retained. Keys are compared with {@link Objects#equals}.
     *
     * @param keyExtractor the function that computes each element's key
     * @param <T>          the element type
     * @param <K>          the key type
     * @return a gatherer that skips consecutive elements with the same key
     * @throws NullPointerException if the key extractor is null
     */
    public static <T, K> Gatherer<T, ?, T> distinctUntilChanged(Function<? super T, ? extends K> keyExtractor) {
        requireNonNull(keyExtractor, "keyExtractor");
        return Gatherer.ofSequential(Previous<K>::new, (previous, element, downstream) -> {
            K key = keyExtractor.apply(element);
            boolean changed = !previous.present || !Objects.equals(previous.value, key);
            previous.set(key);
            return !changed || downstream.push(element);
        });
    }

    /**
     * Pairs each element after the first with its predecessor. The earlier
     * element is on the left. Fewer than two elements produce no pairs.
     *
     * @param <T> the element type
     * @return a gatherer of immutable, overlapping pairs
     */
    public static <T> Gatherer<T, ?, Pair<T, T>> pairwise() {
        return pairwise(Pair::of);
    }

    /**
     * Maps each adjacent pair, passing the earlier element first.
     * For example, adding adjacent elements of {@code [1, 2, 3]} produces
     * {@code [3, 5]}. The mapper may return null.
     *
     * @param mapper the function combining the previous and current elements
     * @param <T>    the element type
     * @param <R>    the result type
     * @return a gatherer of mapped adjacent pairs
     * @throws NullPointerException if the mapper is null
     */
    public static <T, R> Gatherer<T, ?, R> pairwise(BiFunction<? super T, ? super T, ? extends R> mapper) {
        requireNonNull(mapper, "mapper");
        return Gatherer.ofSequential(Previous<T>::new, (previous, element, downstream) -> {
            if (previous.present && !downstream.push(mapper.apply(previous.value, element))) return false;
            previous.set(element);
            return true;
        });
    }

    /**
     * Pairs each element with its zero-based index on the left.
     *
     * @param <T> the element type
     * @return a gatherer of immutable index-element pairs
     */
    public static <T> Gatherer<T, ?, Pair<Long, T>> withIndex() {
        return mapIndexed(Pair::of);
    }

    /**
     * Maps each element with its zero-based index. The mapper may return null.
     *
     * @param mapper the function receiving the index followed by the element
     * @param <T>    the element type
     * @param <R>    the result type
     * @return a gatherer of mapped values
     * @throws NullPointerException if the mapper is null
     */
    public static <T, R> Gatherer<T, ?, R> mapIndexed(BiFunction<? super Long, ? super T, ? extends R> mapper) {
        requireNonNull(mapper, "mapper");
        return Gatherer.ofSequential(Index::new, (index, element, downstream) ->
            downstream.push(mapper.apply(index.next++, element)));
    }

    /**
     * Keeps elements matching a condition on their zero-based input index
     * and value. Skipped elements count toward the index.
     *
     * @param predicate the condition receiving the index followed by the element
     * @param <T>       the element type
     * @return a gatherer of matching elements
     * @throws NullPointerException if the predicate is null
     */
    public static <T> Gatherer<T, ?, T> filterIndexed(BiPredicate<? super Long, ? super T> predicate) {
        requireNonNull(predicate, "predicate");
        return Gatherer.ofSequential(Index::new, (index, element, downstream) ->
            !predicate.test(index.next++, element) || downstream.push(element));
    }

    /**
     * Groups consecutive elements with equal keys into unmodifiable shallow
     * snapshots. A chunk is emitted when the next key differs or the input
     * ends. An infinite run of equal keys would require unbounded storage.
     *
     * <pre>{@code
     * Stream.of("a", "b", "cc", "d").gather(MoreGatherers.chunkBy(String::length))
     *         .toList(); // [[a, b], [cc], [d]]
     * }</pre>
     *
     * @param keyExtractor the function that computes each element's key
     * @param <T>          the element type
     * @param <K>          the key type
     * @return a gatherer of nonempty chunks in encounter order
     * @throws NullPointerException if the key extractor is null
     */
    public static <T, K> Gatherer<T, ?, List<T>> chunkBy(Function<? super T, ? extends K> keyExtractor) {
        requireNonNull(keyExtractor, "keyExtractor");
        class Chunk {
            K key;
            List<T> elements;
        }
        return Gatherer.ofSequential(Chunk::new, (chunk, element, downstream) -> {
            K key = keyExtractor.apply(element);
            if (chunk.elements != null && !Objects.equals(chunk.key, key)) {
                List<T> completed = chunk.elements;
                chunk.elements = null;
                if (!downstream.push(Collections.unmodifiableList(completed))) return false;
            }
            if (chunk.elements == null) {
                chunk.key = key;
                chunk.elements = new ArrayList<>();
            }
            chunk.elements.add(element);
            return true;
        }, (chunk, downstream) -> {
            if (chunk.elements != null && !downstream.isRejecting()) {
                downstream.push(Collections.unmodifiableList(chunk.elements));
            }
        });
    }

    /**
     * Flattens a stream for each input, passing the element followed by its
     * zero-based long index. Each nested stream is consumed sequentially and
     * closed before the next input, including after downstream cancellation
     * or failure. A null stream is treated as empty as in {@link Stream#flatMap}.
     *
     * <pre>{@code
     * Stream.of("a", "b").gather(MoreGatherers.flatMapIndexed(
     *     (value, index) -> Stream.of(value, value + index))).toList();
     * // [a, a0, b, b1]
     * }</pre>
     *
     * @param mapper maps an element and its index to a fresh stream
     * @param <T>    the input element type
     * @param <R>    the nested element type
     * @return a sequential gatherer preserving encounter order
     * @throws NullPointerException if the mapper is null
     * @since 1.0.0
     */
    public static <T, R> Gatherer<T, ?, R> flatMapIndexed(
        ObjLongToObjFunction<? super T, ? extends Stream<? extends R>> mapper
    ) {
        requireNonNull(mapper, "mapper");
        return Gatherer.ofSequential(Index::new, (index, element, downstream) -> {
            try (var nested = mapper.apply(element, index.next++)) {
                // A short-circuiting terminal operation propagates demand through
                // nested flatMap stages. A pull iterator can buffer a whole expansion.
                return nested == null || nested.sequential().allMatch(downstream::push);
            }
        });
    }

    /**
     * Drops the prefix before the first match, retaining that element and
     * the rest of the input. If nothing matches, the result is empty.
     *
     * @param predicate the condition that ends dropping
     * @param <T>       the element type
     * @return a sequential gatherer that includes the first match
     * @throws NullPointerException if the predicate is null
     * @since 1.0.0
     */
    public static <T> Gatherer<T, ?, T> dropUntil(Predicate<? super T> predicate) {
        return dropUntil(predicate, false);
    }

    /**
     * Drops the prefix through and including the first match. Subsequent
     * elements pass through without further predicate calls.
     *
     * @param predicate the condition identifying the last dropped element
     * @param <T>       the element type
     * @return a sequential gatherer that skips the first match
     * @throws NullPointerException if the predicate is null
     * @since 1.0.0
     */
    public static <T> Gatherer<T, ?, T> dropUntilInclusive(Predicate<? super T> predicate) {
        return dropUntil(predicate, true);
    }

    private static <T> Gatherer<T, ?, T> dropUntil(Predicate<? super T> predicate, boolean inclusive) {
        requireNonNull(predicate, "predicate");
        class State {
            boolean matched;
        }
        return Gatherer.ofSequential(State::new, (state, element, downstream) -> {
            if (!state.matched) {
                if (!predicate.test(element)) return true;
                state.matched = true;
                if (inclusive) return true;
            }
            return downstream.push(element);
        });
    }

    /**
     * Emits elements through the first match, including the matching element.
     * If nothing matches, all elements are emitted.
     *
     * @param predicate the condition that ends the stream
     * @param <T>       the element type
     * @return a gatherer of the inclusive prefix
     * @throws NullPointerException if the predicate is null
     */
    public static <T> Gatherer<T, ?, T> takeUntil(Predicate<? super T> predicate) {
        requireNonNull(predicate, "predicate");
        return Gatherer.ofSequential((_, element, downstream) -> {
            boolean stop = predicate.test(element);
            return downstream.push(element) && !stop;
        });
    }

    /**
     * Inserts a separator between adjacent elements, with no leading or
     * trailing separator. Empty and single-element inputs pass through unchanged.
     *
     * @param separator the element to insert, possibly null
     * @param <T>       the element type
     * @return a gatherer that alternates input elements and separators
     */
    public static <T> Gatherer<T, ?, T> intersperse(T separator) {
        class State {
            boolean started;
        }
        return Gatherer.ofSequential(State::new, (state, element, downstream) -> {
            if (state.started && !downstream.push(separator)) return false;
            state.started = true;
            return downstream.push(element);
        });
    }

    /**
     * Merges each successive element into the current accumulated value while
     * the two can be combined. When the predicate fails, the accumulated value
     * is emitted and the incoming element starts the next run. The last value
     * is emitted when the input ends. A merge may produce null.
     *
     * <pre>{@code
     * Stream.of(2, 3, 1, 4).gather(MoreGatherers.collapse(
     *         (sum, next) -> sum + next <= 5, Integer::sum)).toList(); // [5, 5]
     * }</pre>
     *
     * @param canMerge the condition receiving the accumulated value and the next element
     * @param merger   the function combining the same two arguments
     * @param <T>      the element type
     * @return a gatherer of accumulated values in encounter order
     * @throws NullPointerException if either callback is null
     */
    public static <T> Gatherer<T, ?, T> collapse(
        BiPredicate<? super T, ? super T> canMerge, BinaryOperator<T> merger
    ) {
        requireNonNull(canMerge, "canMerge");
        requireNonNull(merger, "merger");
        return Gatherer.ofSequential(Previous<T>::new, (current, element, downstream) -> {
            if (current.present) {
                if (canMerge.test(current.value, element)) {
                    current.value = merger.apply(current.value, element);
                    return true;
                }
                current.present = false;
                if (!downstream.push(current.value)) return false;
            }
            current.set(element);
            return true;
        }, (current, downstream) -> {
            if (current.present && !downstream.isRejecting()) downstream.push(current.value);
        });
    }
}
