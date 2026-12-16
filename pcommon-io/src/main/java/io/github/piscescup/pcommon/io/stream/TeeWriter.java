package io.github.piscescup.pcommon.io.stream;

import java.io.FilterWriter;
import java.io.IOException;
import java.io.Writer;

import static java.util.Objects.requireNonNull;

/**
 * Writes characters to a primary writer followed by a second writer.
 * A write failure may leave the destinations out of sync. Flushing and
 * closing attempt both writers, preserving the first failure.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TeeWriter extends FilterWriter {
    private final Writer branch;
    private boolean closed;

    /**
     * Connects two character destinations.
     *
     * @param writer the primary destination
     * @param branch the secondary destination
     */
    public TeeWriter(Writer writer, Writer branch) {
        super(requireNonNull(writer, "writer"));
        this.branch = requireNonNull(branch, "branch");
    }

    @Override
    public void write(int value) throws IOException {
        ensureOpen();
        out.write(value);
        branch.write(value);
    }

    @Override
    public void write(char[] buffer, int offset, int length) throws IOException {
        ensureOpen();
        out.write(buffer, offset, length);
        branch.write(buffer, offset, length);
    }

    @Override
    public void write(String text, int offset, int length) throws IOException {
        ensureOpen();
        out.write(text, offset, length);
        branch.write(text, offset, length);
    }

    @Override
    public void flush() throws IOException {
        ensureOpen();
        TeeSupport.runBoth(out::flush, branch::flush);
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Writer closed");
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        TeeSupport.runBoth(out::close, branch::close);
    }
}
