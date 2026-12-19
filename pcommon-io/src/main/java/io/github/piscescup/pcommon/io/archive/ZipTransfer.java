package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.transfer.CopyProgress;
import io.github.piscescup.pcommon.io.transfer.ProgressListener;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.time.Duration;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipException;

/**
 * Per-operation byte accounting for both ZIP directions. The declared total
 * is used for progress only. Actual counts are checked before each write.
 *
 * @implNote All entries share a buffer. Near either limit a read probes at
 * most one additional byte, avoiding overflow even for a maximum long limit.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class ZipTransfer {
    private final long started = System.nanoTime();
    private final byte[] buffer = new byte[16384];
    private final long maximum;
    private final BooleanSupplier cancelled;
    private final ProgressListener listener;
    private long transferred;
    private long total;

    ZipTransfer(DataSize maximum, BooleanSupplier cancelled, ProgressListener listener) {
        this.maximum = maximum.toBytes();
        this.cancelled = cancelled;
        this.listener = listener;
    }

    void check() throws InterruptedIOException {
        if (cancelled.getAsBoolean()) throw new InterruptedIOException("ZIP operation cancelled");
    }

    void plan(long size) throws SizeLimitExceededException {
        if (size > maximum - total) throw new SizeLimitExceededException(DataSize.ofBytes(maximum));
        total += size;
    }

    /**
     * Copies a single entry without closing either stream.
     *
     * @param input    the uncompressed source
     * @param output   the data sink
     * @param expected the size recorded in the plan
     * @param limit    the maximum uncompressed size of this entry
     * @throws IOException on a limit, size mismatch, cancellation or I/O failure
     */
    void copy(InputStream input, OutputStream output, long expected, long limit) throws IOException {
        long received = 0;
        while (true) {
            check();
            long remaining = Math.min(limit - received, maximum - transferred);
            int request = remaining >= buffer.length ? buffer.length : (int) remaining + 1;
            int count = input.read(buffer, 0, request);
            if (count < 0) break;
            if (count > limit - received) throw new SizeLimitExceededException(DataSize.ofBytes(limit));
            if (count > maximum - transferred) throw new SizeLimitExceededException(DataSize.ofBytes(maximum));
            if (count > expected - received) throw new ZipException("Entry exceeds its expected size");
            output.write(buffer, 0, count);
            received += count;
            transferred += count;
            listener.onProgress(new CopyProgress(size(), Optional.of(DataSize.ofBytes(total)),
                Duration.ofNanos(System.nanoTime() - started)));
        }
        if (received != expected) throw new ZipException("Entry shorter than its expected size");
    }

    DataSize size() {
        return DataSize.ofBytes(transferred);
    }
}
