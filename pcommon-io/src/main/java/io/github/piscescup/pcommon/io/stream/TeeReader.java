package io.github.piscescup.pcommon.io.stream;

import java.io.FilterReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;

import static java.util.Objects.requireNonNull;

/**
 * Copies characters returned by reads to a writer. Skipped characters are
 * omitted and characters reread after reset are copied again. A branch
 * failure occurs after consumption from the reader. Closing attempts both
 * resources, preserving the first failure.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TeeReader extends FilterReader {
    private final Writer branch;
    private boolean closed;

    /**
     * Connects a reader and the destination for observed characters.
     *
     * @param reader the character source
     * @param branch the destination for copied characters
     */
    public TeeReader(Reader reader, Writer branch) {
        super(requireNonNull(reader, "reader"));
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
    public int read(char[] buffer, int offset, int length) throws IOException {
        ensureOpen();
        int count = in.read(buffer, offset, length);
        if (count > 0) branch.write(buffer, offset, count);
        return count;
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Reader closed");
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        TeeSupport.runBoth(in::close, branch::close);
    }
}
