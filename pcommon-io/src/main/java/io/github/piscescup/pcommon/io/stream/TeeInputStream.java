package io.github.piscescup.pcommon.io.stream;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * Copies bytes returned by reads to a second stream. Skipped bytes are omitted,
 * bytes reread after a reset are copied again. A branch failure occurs after
 * consumption from the input. Closing attempts to close both streams.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TeeInputStream extends FilterInputStream {
    private final OutputStream branch;
    private boolean closed;

    /**
     * Connects the source to a second destination.
     *
     * @param input  the source
     * @param branch the destination for the copied bytes
     */
    public TeeInputStream(InputStream input, OutputStream branch) {
        super(requireNonNull(input, "input"));
        this.branch = requireNonNull(branch, "branch");
    }

    @Override
    public int read() throws IOException {
        ensureOpen();
        int value = in.read();
        if (value >= 0) branch.write(value);
        return value;
    }

    @Override
    public int read(byte[] bytes, int offset, int length) throws IOException {
        ensureOpen();
        int n = in.read(bytes, offset, length);
        if (n > 0) branch.write(bytes, offset, n);
        return n;
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        TeeSupport.runBoth(in::close, branch::close);
    }
}
