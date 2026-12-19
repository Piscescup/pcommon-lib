package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.PathUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.stream.BoundedInputStream;

import java.io.IOException;
import java.io.PushbackInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static java.nio.file.StandardOpenOption.CREATE_NEW;
import static java.util.Objects.requireNonNull;

/**
 * Utility class for splitting a file into ordered, fixed-maximum-size parts in
 * a single streaming pass.
 *
 * <p>File data is transferred through {@link BoundedInputStream} using bounded
 * memory. Part filenames append {@code .part000001}, {@code .part000002}, and
 * so on (zero-padded to six digits in {@link Locale#ROOT}) to the source
 * filename, and are opened with
 * {@link java.nio.file.StandardOpenOption#CREATE_NEW} so existing files are
 * never overwritten. Pass the returned list in order to {@link FileMerger}.
 *
 * <p>Splitting is not atomic with respect to concurrent observers, which may
 * see partial output while parts are being written. On failure, the method
 * attempts to delete only the part files it created, attaching any cleanup
 * failures as suppressed exceptions. This class is stateless and safe to call
 * concurrently on distinct sources and output directories.
 *
 * <pre>{@code
 * List<Path> parts = FileSplitter.split(source, outputDir, DataSize.ofMebibytes(10));
 * Path merged = FileMerger.merge(parts, target);
 * }</pre>
 *
 * @see FileMerger
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileSplitter {
    private FileSplitter() {
    }

    /**
     * Writes nonempty parts of at most the requested size. Creates the
     * directory if necessary and never overwrites an existing part. On failure
     * attempts to remove only parts created by this call. Other processes may
     * observe partial output while splitting.
     *
     * @param source    the file to read
     * @param directory the destination directory
     * @param partSize  the positive size of each part except possibly the last
     * @return immutable part paths in order, empty for an empty file
     * @throws IllegalArgumentException if the part size is zero
     * @throws IOException              if a part exists or reading, writing or closing fails
     */
    public static List<Path> split(Path source, Path directory, DataSize partSize) throws IOException {
        if (partSize.toBytes() == 0) throw new IllegalArgumentException("Part size must be positive");
        requireNonNull(directory, "directory");
        var parts = new ArrayList<Path>();
        try (var input = new PushbackInputStream(Files.newInputStream(source))) {
            Files.createDirectories(directory);
            int first;
            while ((first = input.read()) != -1) {
                input.unread(first);
                String suffix = String.format(Locale.ROOT, ".part%06d", parts.size() + 1L);
                var name = source.getFileSystem().getPath(source.getFileName() + suffix);
                var part = PathUtils.resolveRelative(directory, name);
                try (var output = Files.newOutputStream(part, CREATE_NEW)) {
                    parts.add(part);
                    new BoundedInputStream(input, partSize).transferTo(output);
                }
            }
            return List.copyOf(parts);
        } catch (IOException | RuntimeException | Error failure) {
            for (var part : parts) {
                try {
                    Files.deleteIfExists(part);
                } catch (IOException | RuntimeException cleanup) {
                    failure.addSuppressed(cleanup);
                }
            }
            throw failure;
        }
    }
}
