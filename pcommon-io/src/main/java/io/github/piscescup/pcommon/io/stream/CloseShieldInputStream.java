package io.github.piscescup.pcommon.io.stream;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

import static java.util.Objects.requireNonNull;

/**
 * A closeable view that leaves its underlying input open for the owner.
 * Closing the view detaches it from the source. Subsequent reads fail.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CloseShieldInputStream extends FilterInputStream {
    /**
     * Shields an input from a consumer that closes its resources.
     *
     * @param input the caller-owned source
     */
    public CloseShieldInputStream(InputStream input) {
        super(requireNonNull(input, "input"));
    }

    @Override
    public void close() throws IOException {
        in = InputStream.nullInputStream();
        in.close();
    }
}
