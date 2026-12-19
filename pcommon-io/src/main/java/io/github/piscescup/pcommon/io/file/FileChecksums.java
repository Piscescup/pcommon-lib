package io.github.piscescup.pcommon.io.file;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.zip.CRC32;
import java.util.zip.CheckedOutputStream;

/**
 * Utility methods for computing streaming checksums and message digests of
 * regular files.
 *
 * <p>Each method reads the file in a single pass via
 * {@link java.io.InputStream#transferTo(OutputStream)} without loading the full
 * contents into memory, owns its opened channel and digest or CRC state, and
 * closes them before returning or throwing. Non-regular entries—including a
 * final symbolic link—are rejected.
 *
 * <p>Methods are stateless and safe to call concurrently from multiple threads.
 * However, a file is not locked during hashing; if it is modified while being
 * read, the computed value may reflect an inconsistent view of its contents.
 *
 * <pre>{@code
 * String sha256 = FileChecksums.sha256(path);
 * long crc = FileChecksums.crc32(path);
 * String sha1 = FileChecksums.digest(path, "SHA-1");
 * }</pre>
 *
 * @see FileInfo
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileChecksums {
    private FileChecksums() {
    }

    /**
     * Computes SHA-256 in a single pass.
     *
     * @param path the regular file
     * @return 64 lower-case hexadecimal digits
     * @throws IOException if the file cannot be read
     */
    public static String sha256(Path path) throws IOException {
        return digest(path, "SHA-256");
    }

    /**
     * Computes SHA-512 in a single pass.
     *
     * @param path the regular file
     * @return 128 lower-case hexadecimal digits
     * @throws IOException if the file cannot be read
     */
    public static String sha512(Path path) throws IOException {
        return digest(path, "SHA-512");
    }

    /**
     * Computes a message digest with the selected JCA algorithm.
     *
     * @param path      the regular file
     * @param algorithm the digest algorithm name
     * @return the lower-case hexadecimal digest
     * @throws IllegalArgumentException if the algorithm is unavailable
     * @throws IOException              if the file cannot be read
     */
    public static String digest(Path path, String algorithm) throws IOException {
        return HexFormat.of().formatHex(compute(path, algorithm));
    }

    /**
     * Streams a file through the named digest and compares the result with
     * {@link MessageDigest#isEqual(byte[], byte[])}. Hexadecimal input
     * accepts both letter cases. A well-formed digest of a different length
     * is a mismatch.
     *
     * @param path        the regular file
     * @param algorithm   the JCA digest algorithm name
     * @param expectedHex the expected hexadecimal digest without separators
     * @return true if the digest bytes match
     * @throws IllegalArgumentException if the hex is malformed or the algorithm is unavailable
     * @throws IOException if the file cannot be read
     * @since 1.0.0
     */
    public static boolean verify(Path path, String algorithm, String expectedHex) throws IOException {
        byte[] expected = HexFormat.of().parseHex(expectedHex);
        return MessageDigest.isEqual(compute(path, algorithm), expected);
    }

    private static byte[] compute(Path path, String algorithm) throws IOException {
        try {
            var digest = MessageDigest.getInstance(algorithm);
            update(path, new DigestOutputStream(OutputStream.nullOutputStream(), digest));
            return digest.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalArgumentException("Unavailable digest algorithm: " + algorithm, e);
        }
    }

    /**
     * Computes the CRC-32 checksum in a single pass.
     *
     * @param path the regular file
     * @return the unsigned 32-bit checksum
     * @throws IOException if the file cannot be read
     */
    public static long crc32(Path path) throws IOException {
        var crc = new CRC32();
        update(path, new CheckedOutputStream(OutputStream.nullOutputStream(), crc));
        return crc.getValue();
    }

    private static void update(Path path, OutputStream output) throws IOException {
        try (output; var input = Channels.newInputStream(FileInfo.openRegularFile(path))) {
            input.transferTo(output);
        }
    }
}
