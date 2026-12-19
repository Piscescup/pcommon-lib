package io.github.piscescup.pcommon.io.stream;

import java.io.FilterReader;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;

import static java.util.Objects.requireNonNull;

/**
 * A {@link Reader} decorator that copies every character returned by
 * {@link #read()} and {@link #read(char[], int, int)} to a secondary
 * {@link Writer} branch. Characters skipped via
 * {@link FilterReader#skip(long)} are not copied, and characters reread after a
 * reset are copied again.
 *
 * <p>Because characters are written to the branch after being read from the
 * source, a failure when writing to the branch occurs after those characters
 * have already been consumed from the underlying reader. This class never
 * flushes the branch.
 *
 * <p>{@link #close()} is idempotent and attempts to close the primary reader
 * first and then the branch even if closing the reader fails. If both fail
 * with {@link IOException}, {@link RuntimeException}, or {@link Error}, the
 * first failure is propagated and any distinct second failure is added as a
 * suppressed exception. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var tee = new TeeReader(source, transcript)) {
 *     tee.transferTo(consumer);
 * }
 * }</pre>
 *
 * @apiNote {@link #read()} and {@link #read(char[], int, int)} throw
 * {@link IOException} after {@link #close()}; {@code skip}, {@code ready},
 * {@code mark}, and {@code reset} are inherited directly from
 * {@link FilterReader} and do not check the closed state. See {@link TeeWriter}
 * and {@link TeeInputStream} for related tees.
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
