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
 * Encodes a reader incrementally as a byte stream. A trailing high surrogate
 * is retained across reads and the encoder is flushed at EOF. Malformed or
 * unmappable characters are reported as I/O errors. Closing closes the reader.
 * Mark and reset are unsupported. A read or encoding failure is terminal.
 *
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
