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
 * Streaming checksums of regular files. Each call owns its channel and
 * digest state. A final symbolic link is rejected. The file may change
 * while being read.
 *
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
        try {
            var digest = MessageDigest.getInstance(algorithm);
            update(path, new DigestOutputStream(OutputStream.nullOutputStream(), digest));
            return HexFormat.of().formatHex(digest.digest());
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
