package io.github.piscescup.pcommon.io.stream;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link InputStream} adapter that lazily encodes characters from a
 * {@link Reader} using a {@link Charset}. No characters are read from the
 * source until the first nonzero read. Trailing high surrogates are retained
 * across buffer refills and combined with the next character, and the
 * {@link CharsetEncoder} is flushed when the reader reaches EOF.
 *
 * <p>Because the encoder is obtained from {@link Charset#newEncoder()} with its
 * default {@link java.nio.charset.CodingErrorAction#REPORT} actions, malformed
 * or unmappable input (including a lone trailing high surrogate at EOF) throws
 * {@link java.nio.charset.CharacterCodingException}, a subclass of
 * {@link IOException}. An {@link IOException} is also thrown if the reader
 * returns {@code 0} for a nonempty read, if the encoder consumes no characters
 * from a full buffer, or if the encoder makes no progress on overflow.
 *
 * <p>Any read or encoding failure ({@link IOException} or
 * {@link RuntimeException}) is terminal: subsequent reads and
 * {@link #available()} calls throw {@link IOException}.
 * {@link #read(byte[], int, int)} validates array bounds before checking
 * whether the stream is closed or failed. {@link #available()} reports only the
 * already-encoded bytes buffered internally and never reads from the underlying
 * reader. Mark and reset are unsupported. {@link #close()} is idempotent and
 * closes the underlying {@link Reader}. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var input = new ReaderInputStream(reader, StandardCharsets.UTF_8)) {
 *     input.transferTo(destination);
 * }
 * }</pre>
 *
 * @apiNote See {@link WriterOutputStream} for the reverse adaptation from bytes
 * to characters.
 * @implNote Encodes incrementally with a 4096-char input buffer and an
 * 8192-byte output buffer, draining all buffered output bytes before issuing
 * another read against the underlying {@link Reader}.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ReaderInputStream extends InputStream {
    private final Reader reader;
    private final CharsetEncoder encoder;
    private final CharBuffer chars = CharBuffer.allocate(4096).flip();
    private final ByteBuffer bytes = ByteBuffer.allocate(8192).flip();
    private boolean endOfInput;
    private boolean flushing;
    private boolean finished;
    private boolean failed;
    private boolean closed;

    /**
     * Creates a lazy encoding stream. No characters are read until the first read.
     *
     * @param reader  the character source
     * @param charset the encoding to use
     */
    public ReaderInputStream(Reader reader, Charset charset) {
        this.reader = requireNonNull(reader, "reader");
        encoder = requireNonNull(charset, "charset").newEncoder();
    }

    @Override
    public int read() throws IOException {
        ensureOpen();
        return fill() ? Byte.toUnsignedInt(bytes.get()) : -1;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, buffer.length);
        ensureOpen();
        if (length == 0) return 0;
        if (!fill()) return -1;
        int count = Math.min(length, bytes.remaining());
        bytes.get(buffer, offset, count);
        return count;
    }

    private boolean fill() throws IOException {
        if (bytes.hasRemaining()) return true;
        bytes.clear();
        try {
            while (!finished && bytes.position() == 0) {
                var result = flushing ? encoder.flush(bytes) : encoder.encode(chars, bytes, endOfInput);
                if (result.isError()) result.throwException();
                if (result.isOverflow()) {
                    if (bytes.position() == 0) throw new IOException("Encoder made no progress");
                } else if (flushing) {
                    finished = true;
                } else if (endOfInput) {
                    flushing = true;
                } else if (bytes.position() == 0) {
                    // Do not block on the next read while encoded bytes are available.
                    readCharacters();
                }
            }
            return bytes.flip().hasRemaining();
        } catch (IOException | RuntimeException failure) {
            failed = true;
            throw failure;
        }
    }

    private void readCharacters() throws IOException {
        chars.compact();
        if (!chars.hasRemaining()) throw new IOException("Encoder consumed no characters");
        int count = reader.read(chars.array(), chars.position(), chars.remaining());
        if (count == 0) throw new IOException("Reader returned zero characters for a nonempty read");
        if (count < 0) endOfInput = true;
        else chars.position(chars.position() + count);
        chars.flip();
    }

    @Override
    public int available() throws IOException {
        ensureOpen();
        return bytes.remaining();
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
        if (failed) throw new IOException("Previous read or encoding failed");
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        reader.close();
    }
}
