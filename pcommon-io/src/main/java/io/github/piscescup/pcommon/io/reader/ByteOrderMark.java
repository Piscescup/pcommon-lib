package io.github.piscescup.pcommon.io.reader;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * Unicode byte order mark (BOM) signatures recognized at the beginning of a
 * byte stream.
 *
 * <p>Constants are declared in descending signature-length order so that
 * {@link #detect(byte[])} matches four-byte {@link #UTF_32LE}
 * ({@code FF FE 00 00}) before two-byte {@link #UTF_16LE} ({@code FF FE}).
 * {@link #bytes()} returns a defensive copy of the internal byte array, and
 * {@link #detect(byte[])} rejects a {@code null} prefix with
 * {@link NullPointerException}.
 *
 * <p>Enum constants are immutable and thread-safe.
 *
 * <pre>{@code
 * byte[] prefix = input.readNBytes(4);
 * Optional<ByteOrderMark> mark = ByteOrderMark.detect(prefix);
 * Charset charset = mark.map(ByteOrderMark::charset).orElse(StandardCharsets.UTF_8);
 * }</pre>
 *
 * @apiNote When decoding a byte stream directly, prefer {@link BomReader},
 * which strips the BOM consistently across encodings—including JDK
 * {@code UTF-32BE} and {@code UTF-32LE} decoders that already consume a
 * matching leading BOM on their own.
 *
 * @see BomReader
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public enum ByteOrderMark {
    /**
     * Big-endian UTF-32.
     */
    UTF_32BE(StandardCharsets.UTF_32BE, 0x00, 0x00, 0xFE, 0xFF),
    /**
     * Little-endian UTF-32.
     */
    UTF_32LE(StandardCharsets.UTF_32LE, 0xFF, 0xFE, 0x00, 0x00),
    /**
     * UTF-8.
     */
    UTF_8(StandardCharsets.UTF_8, 0xEF, 0xBB, 0xBF),
    /**
     * Big-endian UTF-16.
     */
    UTF_16BE(StandardCharsets.UTF_16BE, 0xFE, 0xFF),
    /**
     * Little-endian UTF-16.
     */
    UTF_16LE(StandardCharsets.UTF_16LE, 0xFF, 0xFE);

    private final Charset charset;
    private final byte[] signature;

    ByteOrderMark(Charset charset, int... bytes) {
        this.charset = charset;
        signature = new byte[bytes.length];
        for (int i = 0; i < bytes.length; i++) signature[i] = (byte) bytes[i];
    }

    /**
     * {@return the encoding indicated by this signature}
     */
    public Charset charset() {
        return charset;
    }

    /**
     * {@return a copy of the signature}
     */
    public byte[] bytes() {
        return signature.clone();
    }

    /**
     * {@return the number of bytes in this signature}
     */
    public int length() {
        return signature.length;
    }

    // The JDK's UTF-32 decoders and BOM-writing variants consume a matching BOM.
    // Check optional charset names without requiring their providers at startup.
    static boolean decoderConsumesBom(Charset charset) {
        return charset.equals(StandardCharsets.UTF_16) || charset.equals(StandardCharsets.UTF_32)
            || charset.equals(StandardCharsets.UTF_32LE) || charset.equals(StandardCharsets.UTF_32BE)
            || charset.name().equalsIgnoreCase("x-UTF-16LE-BOM")
            || charset.name().equalsIgnoreCase("X-UTF-32LE-BOM")
            || charset.name().equalsIgnoreCase("X-UTF-32BE-BOM");
    }

    /**
     * Identifies the longest complete signature at the start of the array.
     *
     * @param prefix the first bytes of the input, ideally at least four
     * @return the detected signature, empty for unmarked input
     */
    public static Optional<ByteOrderMark> detect(byte[] prefix) {
        requireNonNull(prefix, "prefix");
        for (var mark : values()) {
            int n = mark.length();
            if (prefix.length >= n && Arrays.equals(prefix, 0, n, mark.signature, 0, n)) {
                return Optional.of(mark);
            }
        }
        return Optional.empty();
    }
}
