package io.github.piscescup.pcommon.stream;

import java.util.Spliterator;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;

/**
 * Resumes an unsized stream at the last value handed to a stream combinator. Calling
 * tryAdvance on a flatMap pipeline can buffer an entire expansion. Instead,
 * forEachRemaining pushes values directly, and a virtual thread lets us
 * suspend that call until the next value is requested.
 */
final class MergeCursor<T> implements AutoCloseable {
    private final Spliterator<T> source;
    private final Semaphore demand = new Semaphore(0);
    private final Semaphore ready = new Semaphore(0);

    // Only one side runs between handoffs. The semaphores also publish these fields.
    private boolean started;
    private boolean cancelled;
    private boolean finished;
    private T value;
    private Throwable failure;

    MergeCursor(Spliterator<T> source) {
        this.source = source;
    }

    boolean advance(Consumer<? super T> action) {
        if (finished) return false;
        if (started) {
            demand.release();
        } else {
            Thread.startVirtualThread(this::produce);
            started = true;
        }
        awaitResult();
        if (finished) return false;
        T next = value;
        value = null;
        action.accept(next);
        return true;
    }

    private void produce() {
        try {
            source.forEachRemaining(element -> {
                // An upstream that swallowed Stop must never publish a value to close().
                if (cancelled) throw new Stop();
                value = element;
                ready.release();
                demand.acquireUninterruptibly();
                if (cancelled) throw new Stop();
            });
        } catch (Stop stop) {
            // A nested stream can fail while flatMap closes it on cancellation.
            for (Throwable closing : stop.getSuppressed()) {
                if (failure == null) failure = closing;
                else if (failure != closing) failure.addSuppressed(closing);
            }
        } catch (Throwable problem) {
            failure = problem;
        } finally {
            finished = true;
            ready.release();
        }
    }

    private void awaitResult() {
        ready.acquireUninterruptibly();
        if (failure instanceof RuntimeException problem) throw problem;
        if (failure instanceof Error problem) throw problem;
        if (failure != null) throw new IllegalStateException(failure);
    }

    @Override
    public void close() {
        if (!started || finished) return;
        cancelled = true;
        demand.release();
        awaitResult();
    }

    // Consumer has no cancellation signal. Unwind even through mapMulti handlers
    // that catch Exception around sink.accept(). Keep nested close failures.
    private static final class Stop extends Error {
        private static final long serialVersionUID = 1L;

        Stop() {
            super(null, null, true, false);
        }
    }
}
