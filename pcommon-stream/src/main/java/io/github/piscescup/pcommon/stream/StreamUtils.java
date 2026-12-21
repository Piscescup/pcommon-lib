package io.github.piscescup.pcommon.stream;

import io.github.piscescup.pcommon.collect.CollectionUtils;
import io.github.piscescup.pcommon.function.QuadFunction;
import io.github.piscescup.pcommon.function.QuinFunction;
import io.github.piscescup.pcommon.function.TriFunction;
import io.github.piscescup.pcommon.lang.pair.Pair;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Gatherer;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Creates sequential streams and combines their elements in encounter order.
 * Null elements are passed to mappers unchanged.
 *
 * <p>Each input stream must be distinct and unused. Combining streams takes
 * ownership of their traversal. Closing the result closes all inputs in
 * argument order. If opening a traversal fails, all input streams are
 * closed. Use try-with-resources when the inputs hold resources or
 * when stopping an iterator or spliterator early.
 *
 * <p>An input without a known exact size is traversed on a virtual thread
 * so a {@link Stream#flatMap} expansion can pause between elements.
 * Upstream callbacks on such inputs must not depend on the caller's
 * thread-local state or on locks held by the caller.
 *
 * <p>Zip stops at the shortest input. When its length is unknown, looking
 * for the next complete group may read one extra element from earlier inputs.
 *
 * <pre>{@code
 * StreamUtils.zip(Stream.of(1, 2), Stream.of(3, 4), Integer::sum).toList(); // [4, 6]
 * StreamUtils.cycle(List.of("a", "b")).limit(3).toList();                   // [a, b, a]
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class StreamUtils {
    private StreamUtils() {
    }

    /**
     * Streams the elements of a collection, treating a missing collection as empty.
     *
     * @param collection the source collection, possibly null
     * @param <T>        the element type
     * @return a sequential stream of the collection's elements
     */
    public static <T> Stream<T> ofNullable(Collection<T> collection) {
        return CollectionUtils.emptyIfNull(collection).stream();
    }

    /**
     * Repeats a shallow snapshot of a collection in encounter order.
     * Use a short-circuiting operation such as {@link Stream#limit(long)}
     * to bound traversal of a nonempty cycle.
     *
     * @param collection the elements to repeat
     * @param <T>        the element type
     * @return an infinite stream, or an empty stream if the collection is empty
     * @throws NullPointerException if the collection is null
     */
    public static <T> Stream<T> cycle(Collection<? extends T> collection) {
        List<T> elements = new ArrayList<>(requireNonNull(collection, "collection"));
        if (elements.isEmpty()) return Stream.empty();
        return IntStream.iterate(0, i -> i + 1 == elements.size() ? 0 : i + 1)
            .mapToObj(elements::get);
    }

    /**
     * Pairs elements at matching positions up to the end of the shorter stream.
     *
     * @param left  the left elements
     * @param right the right elements
     * @param <L>   the left element type
     * @param <R>   the right element type
     * @return a stream of immutable pairs
     * @throws NullPointerException if either stream is null
     */
    public static <L, R> Stream<Pair<L, R>> zip(Stream<? extends L> left, Stream<? extends R> right) {
        return zip(left, right, Pair::of);
    }

    /**
     * Combines elements at matching positions until the shortest stream ends.
     * The mapper runs once per complete group of inputs.
     *
     * @param first  the first stream
     * @param second the second stream
     * @param mapper the function to apply to each group
     * @param <A>    the first element type
     * @param <B>    the second element type
     * @param <R>    the result type
     * @return the mapped values in encounter order
     * @throws NullPointerException if any stream or the mapper is null
     */
    public static <A, B, R> Stream<R> zip(
        Stream<? extends A> first,
        Stream<? extends B> second,
        BiFunction<? super A, ? super B, ? extends R> mapper
    ) {
        requireNonNull(mapper, "mapper");
        var a = new Input<>(first);
        var b = new Input<>(second);
        return zipInputs(() -> mapper.apply(a.next(), b.next()), a, b);
    }

    /**
     * Combines elements at matching positions until the shortest stream ends.
     * The mapper runs once per complete group of inputs.
     *
     * @param first  the first stream
     * @param second the second stream
     * @param third  the third stream
     * @param mapper the function to apply to each group
     * @param <A>    the first element type
     * @param <B>    the second element type
     * @param <C>    the third element type
     * @param <R>    the result type
     * @return the mapped values in encounter order
     * @throws NullPointerException if any stream or the mapper is null
     */
    public static <A, B, C, R> Stream<R> zip(
        Stream<? extends A> first,
        Stream<? extends B> second,
        Stream<? extends C> third,
        TriFunction<? super A, ? super B, ? super C, ? extends R> mapper
    ) {
        requireNonNull(mapper, "mapper");
        var a = new Input<>(first);
        var b = new Input<>(second);
        var c = new Input<>(third);
        return zipInputs(() -> mapper.apply(a.next(), b.next(), c.next()), a, b, c);
    }

    /**
     * Combines elements at matching positions until the shortest stream ends.
     * The mapper runs once per complete group of inputs.
     *
     * @param first  the first stream
     * @param second the second stream
     * @param third  the third stream
     * @param fourth the fourth stream
     * @param mapper the function to apply to each group
     * @param <A>    the first element type
     * @param <B>    the second element type
     * @param <C>    the third element type
     * @param <D>    the fourth element type
     * @param <R>    the result type
     * @return the mapped values in encounter order
     * @throws NullPointerException if any stream or the mapper is null
     */
    public static <A, B, C, D, R> Stream<R> zip(
        Stream<? extends A> first,
        Stream<? extends B> second,
        Stream<? extends C> third,
        Stream<? extends D> fourth,
        QuadFunction<? super A, ? super B, ? super C, ? super D, ? extends R> mapper
    ) {
        requireNonNull(mapper, "mapper");
        var a = new Input<>(first);
        var b = new Input<>(second);
        var c = new Input<>(third);
        var d = new Input<>(fourth);
        return zipInputs(() -> mapper.apply(a.next(), b.next(), c.next(), d.next()), a, b, c, d);
    }

    /**
     * Combines elements at matching positions until the shortest stream ends.
     * The mapper runs once per complete group of inputs.
     *
     * @param first  the first stream
     * @param second the second stream
     * @param third  the third stream
     * @param fourth the fourth stream
     * @param fifth  the fifth stream
     * @param mapper the function to apply to each group
     * @param <A>    the first element type
     * @param <B>    the second element type
     * @param <C>    the third element type
     * @param <D>    the fourth element type
     * @param <E>    the fifth element type
     * @param <R>    the result type
     * @return the mapped values in encounter order
     * @throws NullPointerException if any stream or the mapper is null
     */
    public static <A, B, C, D, E, R> Stream<R> zip(
        Stream<? extends A> first,
        Stream<? extends B> second,
        Stream<? extends C> third,
        Stream<? extends D> fourth,
        Stream<? extends E> fifth,
        QuinFunction<? super A, ? super B, ? super C, ? super D, ? super E, ? extends R> mapper
    ) {
        requireNonNull(mapper, "mapper");
        var a = new Input<>(first);
        var b = new Input<>(second);
        var c = new Input<>(third);
        var d = new Input<>(fourth);
        var e = new Input<>(fifth);
        return zipInputs(() -> mapper.apply(a.next(), b.next(), c.next(), d.next(), e.next()), a, b, c, d, e);
    }

    /**
     * Alternates elements starting on the left. When one stream ends,
     * the remaining elements of the other stream follow in order.
     *
     * @param left  the first stream
     * @param right the second stream
     * @param <T>   the common element type
     * @return the interleaved elements
     * @throws NullPointerException if either stream is null
     */
    public static <T> Stream<T> interleave(Stream<? extends T> left, Stream<? extends T> right) {
        var a = new Input<>(left);
        var b = new Input<>(right);
        return new OrderedSource<T>(a, b) {
            private boolean leftTurn = true;

            @Override
            boolean advance(Consumer<? super T> action) {
                var first = leftTurn ? a : b;
                var second = leftTurn ? b : a;
                var next = first.hasNext() ? first : second;
                if (!next.hasNext()) return false;
                leftTurn = !leftTurn;
                action.accept(next.next());
                return true;
            }
        }.stream();
    }

    /**
     * Pairs each left element with every right element. See
     * {@link #cartesianProduct(Stream, Stream, BiFunction)} for traversal
     * order and buffering.
     *
     * @param left  the outer stream
     * @param right the inner stream
     * @param <L>   the left element type
     * @param <R>   the right element type
     * @return all pairs, with the right component varying fastest
     * @throws NullPointerException if either stream is null
     */
    public static <L, R> Stream<Pair<L, R>> cartesianProduct(
        Stream<? extends L> left, Stream<? extends R> right
    ) {
        return cartesianProduct(left, right, Pair::of);
    }

    /**
     * Maps every combination, visiting all right elements for each left
     * element. The first row caches right elements on demand for later rows.
     * With an infinite right stream, traversal stays on the first row and
     * the cache grows with each result. Limit the right stream to bound it.
     *
     * <pre>{@code
     * StreamUtils.cartesianProduct(Stream.of("a", "b"), Stream.of(1, 2),
     *         (name, id) -> name + id).toList(); // [a1, a2, b1, b2]
     * }</pre>
     *
     * @param left   the outer stream
     * @param right  the inner stream
     * @param mapper the function to apply to each combination
     * @param <L>    the left element type
     * @param <R>    the right element type
     * @param <T>    the result type
     * @return the mapped combinations, empty if either stream is empty
     * @throws NullPointerException if either stream or the mapper is null
     */
    public static <L, R, T> Stream<T> cartesianProduct(
        Stream<? extends L> left,
        Stream<? extends R> right,
        BiFunction<? super L, ? super R, ? extends T> mapper
    ) {
        requireNonNull(mapper, "mapper");
        var rows = new Input<>(left);
        var columns = new Input<>(right);
        return new OrderedSource<T>(rows, columns) {
            private final List<R> cache = new ArrayList<>();
            private L row;
            private int index;

            @Override
            boolean advance(Consumer<? super T> action) {
                if (cache.isEmpty()) {
                    if (columns.remaining == 0 || !rows.hasNext() || !columns.hasNext()) return false;
                    row = rows.next();
                }
                if (index == cache.size()) {
                    if (columns.hasNext()) {
                        cache.add(columns.next());
                    } else {
                        if (!rows.hasNext()) return false;
                        row = rows.next();
                        index = 0;
                    }
                }
                action.accept(mapper.apply(row, cache.get(index++)));
                return true;
            }
        }.stream();
    }

    /**
     * Lazily merges sorted streams using the supplied order. Equal elements
     * are taken from the earlier input first. Null elements work with a
     * comparator that accepts them. Each input must already be sorted.
     *
     * <p>The first request takes one head from each nonempty input.
     * Subsequent requests replenish only the last selected stream. Upstream
     * operations such as sorting can still need additional work or storage.
     * Unsized inputs are traversed on demand on virtual threads so a
     * {@link Stream#flatMap} expansion can pause between values. Comparisons
     * and downstream processing remain sequential.
     *
     * <p>Closing the result closes every input in collection order. Use
     * try-with-resources, especially for I/O or partial iterator traversal.
     *
     * <pre>{@code
     * try (var merged = StreamUtils.mergeSorted(
     *         List.of(Stream.of(1, 4), Stream.of(2, 3)), Integer::compare)) {
     *     merged.toList(); // [1, 2, 3, 4]
     * }
     * }</pre>
     *
     * @param streams    distinct unused streams in tie-breaking order
     * @param comparator the ordering shared by all inputs
     * @param <T>        the element type
     * @return a sequential stream with an O(k) heap and O(log k) merge work per result
     * @throws NullPointerException if an input or the comparator is null
     * @throws IllegalStateException if an input is already used
     * @since 1.0.0
     */
    public static <T> Stream<T> mergeSorted(Collection<? extends Stream<? extends T>> streams,
                                             Comparator<? super T> comparator) {
        requireNonNull(streams, "streams");
        requireNonNull(comparator, "comparator");
        var inputs = new ArrayList<Input<? extends T>>(streams.size());
        for (var stream : streams) inputs.add(new Input<>(stream));
        var sources = inputs.toArray(Input<?>[]::new);
        record Head<E>(int source, E value) { }
        var heap = new PriorityQueue<Head<T>>((first, second) -> {
            int order = comparator.compare(first.value(), second.value());
            return order != 0 ? order : Integer.compare(first.source(), second.source());
        });
        return new OrderedSource<T>(sources) {
            private int refill = -1;

            private void load(int index) {
                inputs.get(index).advance(value -> heap.add(new Head<>(index, value)));
            }

            @Override
            boolean advance(Consumer<? super T> action) {
                if (refill < 0) {
                    for (int i = 0; i < inputs.size(); i++) load(i);
                } else {
                    load(refill);
                }
                var head = heap.poll();
                if (head == null) return false;
                refill = head.source();
                action.accept(head.value());
                return true;
            }
        }.stream();
    }

    private static <R> Stream<R> zipInputs(Supplier<R> mapper, Input<?>... inputs) {
        return new OrderedSource<R>(inputs) {
            @Override
            boolean advance(Consumer<? super R> action) {
                // Check known lengths first so a shorter sized input stops even an infinite peer.
                for (var input : inputs) {
                    if (input.remaining == 0) return false;
                }
                for (var input : inputs) {
                    if (!input.hasNext()) return false;
                }
                action.accept(mapper.get());
                return true;
            }
        }.stream();
    }

    private static final class Input<T> {
        private final Stream<T> source;
        private Spliterator<T> spliterator;
        private MergeCursor<T> cursor;
        private long remaining;
        private boolean buffered;
        private T value;

        Input(Stream<T> source) {
            this.source = requireNonNull(source, "source");
        }

        void open() {
            spliterator = source.sequential().spliterator();
            remaining = spliterator.getExactSizeIfKnown();
        }

        boolean advance(Consumer<? super T> action) {
            if (remaining >= 0) return spliterator.tryAdvance(action);
            if (cursor == null) cursor = new MergeCursor<>(spliterator);
            return cursor.advance(action);
        }

        void stopCursor() {
            if (cursor != null) cursor.close();
        }

        void close() {
            try (source) {
                stopCursor();
            }
        }

        boolean hasNext() {
            if (remaining == 0) return false;
            // Null can be an element. Repeated probes must not resume the cursor.
            if (!buffered) {
                buffered = advance(element -> value = element);
                if (!buffered) remaining = 0;
            }
            return buffered;
        }

        T next() {
            if (remaining > 0) remaining--;
            T result = value;
            value = null;
            buffered = false;
            return result;
        }
    }

    private abstract static class OrderedSource<T> extends Spliterators.AbstractSpliterator<T> {
        private final Input<?>[] sources;

        OrderedSource(Input<?>... sources) {
            super(Long.MAX_VALUE, ORDERED);
            this.sources = sources;
        }

        abstract boolean advance(Consumer<? super T> action);

        @Override
        public boolean tryAdvance(Consumer<? super T> action) {
            requireNonNull(action, "action");
            try {
                if (advance(action)) return true;
            } catch (RuntimeException | Error failure) {
                closeAll(sources, Input::stopCursor, failure);
                throw failure;
            }
            // A short zip or an empty product can leave another input suspended.
            closeAll(sources, Input::stopCursor, null);
            return false;
        }

        @Override
        public Spliterator<T> trySplit() {
            // Splitting by buffering batches would consume inputs ahead of a short circuit.
            return null;
        }

        // Chaining thousands of onClose handlers can exhaust the call stack.
        private static void closeAll(Input<?>[] inputs, Consumer<Input<?>> close, Throwable primary) {
            Throwable first = primary;
            for (var input : inputs) {
                try {
                    close.accept(input);
                } catch (RuntimeException | Error failure) {
                    if (first == null) first = failure;
                    else if (failure != first) first.addSuppressed(failure);
                }
            }
            if (first == primary) return;
            if (first instanceof RuntimeException failure) throw failure;
            if (first instanceof Error failure) throw failure;
        }

        Stream<T> stream() {
            Stream<T> result = StreamSupport.stream(this, false).onClose(() -> closeAll(sources, Input::close, null));
            try {
                boolean unsized = false;
                for (var input : sources) {
                    input.open();
                    unsized |= input.remaining < 0;
                }
                if (!unsized) return result;
            } catch (RuntimeException | Error failure) {
                // Preserve the original failure if closing an input also fails.
                try (var _ = result) {
                    throw failure;
                }
            }
            // A spliterator never sees downstream cancellation. Observe it one value
            // at a time: gathering the entire result would buffer it on parallel().
            Gatherer<T, ?, T> forward = Gatherer.ofSequential((_, value, downstream) -> {
                if (downstream.push(value)) return true;
                closeAll(sources, Input::stopCursor, null);
                return false;
            });
            return result.flatMap(value -> Stream.of(value).gather(forward));
        }
    }
}
