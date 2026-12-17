package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.function.failable.FailableConsumer;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * Delivers read, EOF, source error and close events synchronously in
 * registration order. Skipped bytes are omitted. Bytes reread after reset
 * generate new events. Observers share the read buffer and must leave it
 * unchanged. A read callback can fail after bytes have been consumed.
 *
 * <p>All observers are attempted on a callback I/O failure. The first
 * failure is propagated with later failures suppressed. Observer failures
 * do not themselves trigger error callbacks. Closing closes the source.
 *
 * <pre>{@code
 * try (var input = ObservableInputStream.builder(source)
 *         .observe(counter).observe(digest).build()) {
 *     input.transferTo(output);
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ObservableInputStream extends FilterInputStream {
    private final List<InputStreamObserver> observers;
    private final byte[] single = new byte[1];
    private boolean completed;
    private boolean closed;

    private ObservableInputStream(InputStream input, List<InputStreamObserver> observers) {
        super(input);
        this.observers = List.copyOf(observers);
    }

    /**
     * Starts configuring a wrapper over the supplied source.
     *
     * @param input the underlying stream
     * @return a builder with no observers
     */
    public static Builder builder(InputStream input) {
        return new Builder(requireNonNull(input, "input"));
    }

    /**
     * Registers callbacks for one input stream.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder implements io.github.piscescup.pcommon.contract.Builder<ObservableInputStream> {
        private final InputStream input;
        private final List<InputStreamObserver> observers = new ArrayList<>();

        private Builder(InputStream input) {
            this.input = input;
        }

        /**
         * Adds a callback recipient in registration order.
         *
         * @param observer the observer to notify
         * @return this builder
         */
        public Builder observe(InputStreamObserver observer) {
            observers.add(requireNonNull(observer, "observer"));
            return this;
        }

        /**
         * {@return a wrapper with a snapshot of the registrations, sharing the original source}
         */
        @Override
        public ObservableInputStream build() {
            return new ObservableInputStream(input, observers);
        }
    }

    @Override
    public int read() throws IOException {
        ensureOpen();
        int value;
        try {
            value = in.read();
        } catch (IOException failure) {
            throw report(failure);
        }
        if (value < 0) complete();
        else {
            single[0] = (byte) value;
            notifyObservers(observer -> observer.onRead(single, 0, 1));
        }
        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, buffer.length);
        ensureOpen();
        if (length == 0) return 0;
        int count;
        try {
            count = in.read(buffer, offset, length);
        } catch (IOException failure) {
            throw report(failure);
        }
        if (count < 0) complete();
        else if (count > 0) notifyObservers(observer -> observer.onRead(buffer, offset, count));
        return count;
    }

    @Override
    public long skip(long count) throws IOException {
        ensureOpen();
        try {
            return in.skip(count);
        } catch (IOException failure) {
            throw report(failure);
        }
    }

    @Override
    public int available() throws IOException {
        ensureOpen();
        try {
            return in.available();
        } catch (IOException failure) {
            throw report(failure);
        }
    }

    @Override
    public synchronized void reset() throws IOException {
        ensureOpen();
        try {
            in.reset();
            completed = false;
        } catch (IOException failure) {
            throw report(failure);
        }
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
    }

    private void complete() throws IOException {
        if (completed) return;
        completed = true;
        notifyObservers(InputStreamObserver::onComplete);
    }

    private IOException report(IOException failure) {
        dispatch(observer -> observer.onError(failure), failure);
        return failure;
    }

    private Throwable dispatch(FailableConsumer<InputStreamObserver, IOException> action, Throwable failure) {
        for (var observer : observers) {
            try {
                action.acceptOrThrow(observer);
            } catch (IOException | RuntimeException e) {
                if (failure == null) failure = e;
                else if (failure != e) failure.addSuppressed(e);
            }
        }
        return failure;
    }

    private void notifyObservers(FailableConsumer<InputStreamObserver, IOException> action) throws IOException {
        rethrow(dispatch(action, null));
    }

    private static void rethrow(Throwable failure) throws IOException {
        if (failure instanceof IOException e) throw e;
        if (failure instanceof RuntimeException e) throw e;
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        Throwable failure = null;
        try {
            in.close();
        } catch (IOException e) {
            failure = report(e);
        } catch (RuntimeException e) {
            failure = e;
        }
        rethrow(dispatch(InputStreamObserver::onClose, failure));
    }
}
