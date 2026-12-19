package io.github.piscescup.pcommon.io.stream;

import java.io.IOException;
import java.io.OutputStream;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;

import static java.util.Objects.checkFromIndexSize;
import static java.util.Objects.requireNonNull;

/**
 * An {@link OutputStream} adapter that incrementally decodes incoming bytes
 * into a {@link Writer} using a {@link Charset}. Incomplete multibyte sequences
 * are retained in an internal buffer across writes and {@link #flush()} calls.
 *
 * <p>Because the decoder is obtained from {@link Charset#newDecoder()} with its
 * default {@link java.nio.charset.CodingErrorAction#REPORT} actions, malformed
 * or unmappable byte sequences (including an incomplete trailing sequence at
 * {@link #close()}) throw {@link java.nio.charset.CharacterCodingException}, a
 * subclass of {@link IOException}. Valid characters decoded before the error
 * within the same call are written to the underlying writer before the
 * exception is thrown. An {@link IOException} is also thrown if the byte
 * buffer is full and the decoder consumes no bytes, or if the decoder makes no
 * progress on overflow.
 *
 * <p>Any decoding or write failure ({@link IOException} or
 * {@link RuntimeException}) is terminal: subsequent writes and flushes throw
 * {@link IOException}. {@link #write(byte[], int, int)} validates array bounds
 * before checking whether the stream is closed or failed. {@link #flush()}
 * flushes the underlying writer without flushing the decoder or rejecting an
 * incomplete trailing byte sequence. {@link #close()} is idempotent, finishes
 * decoding (unless a prior failure occurred), and always closes the underlying
 * {@link Writer}. Instances are not thread-safe.
 *
 * <pre>{@code
 * try (var output = new WriterOutputStream(writer, StandardCharsets.UTF_8)) {
 *     source.transferTo(output);
 *     output.flush();
 * }
 * }</pre>
 *
 * @apiNote See {@link ReaderInputStream} for the reverse adaptation from
 * characters to bytes.
 * @implNote Decodes incrementally with an 8192-byte input buffer and a
 * 4096-char output buffer.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class WriterOutputStream extends OutputStream {
    private final Writer writer;
    private final CharsetDecoder decoder;
    private final ByteBuffer bytes = ByteBuffer.allocate(8192);
    private final CharBuffer chars = CharBuffer.allocate(4096);
    private boolean failed;
    private boolean closed;

    /**
     * Creates a decoding output stream.
     *
     * @param writer  the character destination
     * @param charset the encoding of the incoming bytes
     */
    public WriterOutputStream(Writer writer, Charset charset) {
        this.writer = requireNonNull(writer, "writer");
        decoder = requireNonNull(charset, "charset").newDecoder();
    }

    @Override
    public void write(int value) throws IOException {
        ensureOpen();
        bytes.put((byte) value);
        decode(false);
    }

    @Override
    public void write(byte[] buffer, int offset, int length) throws IOException {
        checkFromIndexSize(offset, length, buffer.length);
        ensureOpen();
        while (length > 0) {
            int count = Math.min(length, bytes.remaining());
            bytes.put(buffer, offset, count);
            offset += count;
            length -= count;
            decode(false);
        }
    }

    private void decode(boolean endOfInput) throws IOException {
        bytes.flip();
        try {
            drain(endOfInput, false);
            bytes.compact();
            if (!bytes.hasRemaining()) throw new IOException("Decoder consumed no bytes");
            if (endOfInput) drain(true, true);
        } catch (IOException | RuntimeException failure) {
            failed = true;
            throw failure;
        }
    }

    private void drain(boolean endOfInput, boolean flushing) throws IOException {
        while (true) {
            chars.clear();
            var result = flushing ? decoder.flush(chars) : decoder.decode(bytes, chars, endOfInput);
            int count = chars.position();
            if (count > 0) writer.write(chars.array(), 0, count);
            if (result.isError()) result.throwException();
            if (result.isUnderflow()) return;
            if (count == 0) throw new IOException("Decoder made no progress");
        }
    }

    private void ensureOpen() throws IOException {
        if (closed) throw new IOException("Stream closed");
        if (failed) throw new IOException("Previous decoding or write failed");
    }

    /**
     * Flushes decoded characters, preserving a partial multibyte sequence.
     *
     * @throws IOException if the stream is closed or flushing fails
     */
    @Override
    public void flush() throws IOException {
        ensureOpen();
        writer.flush();
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        try (writer) {
            if (!failed) decode(true);
        }
    }
}
