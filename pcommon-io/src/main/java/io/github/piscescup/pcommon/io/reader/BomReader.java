package io.github.piscescup.pcommon.io.reader;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

/**
 * A {@link Reader} that detects and removes one leading Unicode byte order mark
 * (BOM) and decodes the remaining bytes strictly using the charset indicated by
 * the mark, or a caller-supplied fallback charset if none is present.
 *
 * <p>Construction wraps the input in a four-byte {@link PushbackInputStream}
 * and may block until up to four bytes or EOF arrive. Decoding uses
 * {@link Charset#newDecoder()} with its default strict error actions, reporting
 * malformed input and unmappable characters. Only a single leading BOM is
 * stripped; subsequent occurrences in the stream remain in the decoded text.
 *
 * <p>This reader owns the underlying {@link InputStream} and closes it when
 * {@link #close()} is called. If initialization fails after the stream has been
 * wrapped, the stream is closed before the failure propagates. A {@code null}
 * fallback charset is rejected before wrapping the stream.
 *
 * <pre>{@code
 * try (var reader = BomReader.open(path, StandardCharsets.ISO_8859_1)) {
 *     Charset effective = reader.charset();
 *     Optional<ByteOrderMark> bom = reader.byteOrderMark();
 *     reader.transferTo(writer);
 * }
 * }</pre>
 *
 * @implNote The JDK's {@code UTF-32BE} and {@code UTF-32LE} decoders consume a
 * matching leading BOM themselves, whereas {@code UTF-8}, {@code UTF-16BE}, and
 * {@code UTF-16LE} do not. {@code BomReader} skips the signature bytes only for
 * encodings whose decoder would otherwise leave them in the character stream.
 *
 * @see ByteOrderMark
 * @see LineReader
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class BomReader extends Reader {
    private final Optional<ByteOrderMark> mark;
    private final Charset charset;
    private final Reader reader;

    /**
     * Uses UTF-8 for unmarked input.
     *
     * @param input the source to own
     * @throws IOException if the prefix cannot be read
     */
    public BomReader(InputStream input) throws IOException {
        this(input, UTF_8);
    }

    /**
     * Uses an explicit fallback encoding.
     *
     * @param input    the source to own
     * @param fallback the charset for unmarked input
     * @throws IOException if reading the prefix fails
     */
    public BomReader(InputStream input, Charset fallback) throws IOException {
        requireNonNull(fallback, "fallback");
        var buffered = new PushbackInputStream(requireNonNull(input, "input"), 4);
        try {
            byte[] prefix = buffered.readNBytes(4);
            mark = ByteOrderMark.detect(prefix);
            charset = mark.map(ByteOrderMark::charset).orElse(fallback);
            int skip = ByteOrderMark.decoderConsumesBom(charset) ? 0 : mark.map(ByteOrderMark::length).orElse(0);
            buffered.unread(prefix, skip, prefix.length - skip);
            reader = new InputStreamReader(buffered, charset.newDecoder());
        } catch (IOException | RuntimeException | Error failure) {
            try (buffered) {
                throw failure;
            }
        }
    }

    /**
     * Opens a file with UTF-8 as the fallback.
     *
     * @param path the input file
     * @return the caller-owned reader
     * @throws IOException if opening or detecting the prefix fails
     */
    public static BomReader open(Path path) throws IOException {
        return open(path, UTF_8);
    }

    /**
     * Opens a file with an explicit fallback.
     *
     * @param path     the input file
     * @param fallback the charset for unmarked input
     * @return the caller-owned reader
     * @throws IOException if opening or detecting the prefix fails
     */
    public static BomReader open(Path path, Charset fallback) throws IOException {
        requireNonNull(fallback, "fallback");
        return new BomReader(Files.newInputStream(path), fallback);
    }

    /**
     * {@return the signature removed from the input, empty if none was found}
     */
    public Optional<ByteOrderMark> byteOrderMark() {
        return mark;
    }

    /**
     * {@return the effective charset}
     */
    public Charset charset() {
        return charset;
    }

    @Override
    public int read(char[] chars, int offset, int length) throws IOException {
        return reader.read(chars, offset, length);
    }

    @Override
    public boolean ready() throws IOException {
        return reader.ready();
    }

    @Override
    public void close() throws IOException {
        reader.close();
    }
}
