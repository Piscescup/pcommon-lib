package io.github.piscescup.pcommon.io.file;

import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HexFormat;

import static java.util.Objects.requireNonNull;

/**
 * An immutable byte pattern at a fixed, zero-based file offset. A match
 * identifies a candidate format and does not validate the entire file.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileSignature {
    /**
     * The eight-byte PNG signature.
     */
    public static final FileSignature PNG = ofHex("89504E470D0A1A0A");
    /**
     * The JPEG start marker and following marker prefix.
     */
    public static final FileSignature JPEG = ofHex("FFD8FF");
    /**
     * The PDF header prefix.
     */
    public static final FileSignature PDF = ofHex("255044462D");
    /**
     * The ZIP local file header, absent in an empty archive.
     */
    public static final FileSignature ZIP = ofHex("504B0304");
    /**
     * The Java class file magic number.
     */
    public static final FileSignature JAVA_CLASS = ofHex("CAFEBABE");

    private final long offset;
    private final byte[] pattern;

    private FileSignature(long offset, byte[] pattern) {
        if (offset < 0) throw new IllegalArgumentException("Negative signature offset");
        if (pattern.length == 0) throw new IllegalArgumentException("Empty signature");
        this.offset = offset;
        this.pattern = pattern;
    }

    /**
     * Parses a signature at the beginning of a file.
     *
     * @param hex a nonempty sequence of hexadecimal byte pairs
     * @return a signature starting at byte zero
     * @throws IllegalArgumentException for empty or malformed hexadecimal input
     */
    public static FileSignature ofHex(String hex) {
        return ofHex(0, hex);
    }

    /**
     * Parses a signature at an arbitrary byte offset.
     *
     * @param offset the nonnegative offset
     * @param hex    a nonempty sequence of hexadecimal byte pairs
     * @return an immutable signature
     * @throws IllegalArgumentException for a negative offset or invalid hexadecimal input
     */
    public static FileSignature ofHex(long offset, String hex) {
        return new FileSignature(offset, HexFormat.of().parseHex(hex));
    }

    /**
     * Captures a defensive copy of a binary signature.
     *
     * @param offset  the nonnegative offset
     * @param pattern the nonempty bytes to match
     * @return an immutable signature
     * @throws IllegalArgumentException for a negative offset or an empty pattern
     */
    public static FileSignature of(long offset, byte[] pattern) {
        return new FileSignature(offset, requireNonNull(pattern, "pattern").clone());
    }

    /**
     * Reads only the signature range. Short files and non-regular entries,
     * including symbolic links, do not match.
     *
     * @param path the path to inspect
     * @return whether the pattern matches in full
     * @throws IOException if the entry cannot be inspected or read
     */
    public boolean matches(Path path) throws IOException {
        return matches(FileInfo.read(path));
    }

    boolean matches(FileInfo info) throws IOException {
        if (!info.regularFile() || offset > info.size().toBytes() - pattern.length) return false;
        try (var channel = FileInfo.openRegularFile(info.path())) {
            channel.position(offset);
            return Arrays.equals(pattern, Channels.newInputStream(channel).readNBytes(pattern.length));
        }
    }
}
