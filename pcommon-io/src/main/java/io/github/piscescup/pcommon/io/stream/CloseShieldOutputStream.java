package io.github.piscescup.pcommon.io.stream;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import static java.util.Objects.requireNonNull;

/**
 * A view that flushes and detaches the underlying destination when closed.
 * It leaves the destination open for its owner. Further writes to the view fail.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CloseShieldOutputStream extends FilterOutputStream {
    private boolean closed;

    /**
     * Shields an output from a consumer that closes its resources.
     *
     * @param output the caller-owned destination
     */
    public CloseShieldOutputStream(OutputStream output) {
        super(requireNonNull(output, "output"));
    }

    @Override
    public void write(byte[] bytes, int offset, int length) throws IOException {
        out.write(bytes, offset, length);
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        OutputStream original = out;
        out = OutputStream.nullOutputStream();
        out.close();
        original.flush();
    }
}
