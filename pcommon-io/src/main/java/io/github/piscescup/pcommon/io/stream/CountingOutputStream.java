package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.size.DataSize;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * Counts bytes in successful write calls. A delegate cannot report how much
 * it wrote before throwing, so a failed write does not increase the count.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CountingOutputStream extends FilterOutputStream {
    private long count;

    /**
     * Starts counting from zero.
     *
     * @param output the destination
     */
    public CountingOutputStream(OutputStream output) {
        super(requireNonNull(output, "output"));
    }

    /**
     * {@return the number of bytes written successfully}
     */
    public long count() {
        return count;
    }

    /**
     * {@return the written byte count as a data size}
     */
    public DataSize size() {
        return DataSize.ofBytes(count);
    }

    @Override
    public void write(int value) throws IOException {
        out.write(value);
        count = Math.incrementExact(count);
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);
        count = Math.addExact(count, length);
    }
}
