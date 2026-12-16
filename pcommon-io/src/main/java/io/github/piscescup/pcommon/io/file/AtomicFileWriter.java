package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.function.failable.FailableConsumer;
import io.github.piscescup.pcommon.function.failable.FailableFunction;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.file.*;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static java.util.Objects.requireNonNull;

/**
 * Stages a complete file in the target directory and requests an atomic move
 * into place. A write or close failure leaves the old file untouched. Cleanup
 * failures are suppressed on the original exception. Parent directories are
 * created as needed.
 *
 * <p>Atomic replacement of an existing entry depends on the file system.
 * The target receives the temporary file's attributes. This operation does
 * not preserve the old permissions or guarantee durability after a power loss.
 * A symbolic link at the target is replaced as a directory entry.
 *
 * <pre>{@code
 * var writer = AtomicFileWriter.to(directory.resolve("settings.txt"));
 * writer.write("port=8080");
 * writer.write(output -> output.write(new byte[] {65, 66}));
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class AtomicFileWriter {
    private final Path target;
    private final Charset charset;
    private final boolean allowFallback;

    private AtomicFileWriter(Path target, Charset charset, boolean allowFallback) {
        this.target = target;
        this.charset = charset;
        this.allowFallback = allowFallback;
    }

    /**
     * Configures a UTF-8 writer requiring an atomic move. No files are
     * accessed until a write method is called.
     *
     * @param target the file to create or replace
     * @return a new immutable writer
     * @throws IllegalArgumentException if the path does not end in a filename
     */
    public static AtomicFileWriter to(Path target) {
        Path name = requireNonNull(target, "target").getFileName();
        if (name == null || name.toString().isEmpty() || name.toString().equals(".") || name.toString().equals("..")) {
            throw new IllegalArgumentException("Expected a target filename");
        }
        return new AtomicFileWriter(target, UTF_8, false);
    }

    /**
     * Selects the encoding for text writes.
     *
     * @param charset the encoding
     * @return a new writer with the selected charset
     */
    public AtomicFileWriter charset(Charset charset) {
        return new AtomicFileWriter(target, requireNonNull(charset, "charset"), allowFallback);
    }

    /**
     * Allows a plain replacing move if atomic moves are unsupported or the
     * provider rejects atomic replacement of an existing file. A failure
     * during this fallback may leave the target in an indeterminate state.
     *
     * @return a new writer with fallback enabled
     */
    public AtomicFileWriter allowNonAtomicFallback() {
        return new AtomicFileWriter(target, charset, true);
    }

    /**
     * Encodes text using the configured charset before replacing the target.
     *
     * @param content the complete new text
     * @return the target path
     * @throws AtomicMoveNotSupportedException if atomic moves are unavailable and required
     * @throws IOException                     if encoding, writing or moving fails
     */
    public Path write(CharSequence content) throws IOException {
        requireNonNull(content, "content");
        stage(temp -> Files.writeString(temp, content, charset));
        return target;
    }

    /**
     * Writes raw bytes independent of the configured text encoding.
     *
     * @param bytes the complete new contents
     * @return the target path
     * @throws AtomicMoveNotSupportedException if atomic moves are unavailable and required
     * @throws IOException                     if writing or moving fails
     */
    public Path write(byte[] bytes) throws IOException {
        requireNonNull(bytes, "bytes");
        stage(temp -> Files.write(temp, bytes));
        return target;
    }

    /**
     * Invokes a callback once with the temporary output stream. The writer
     * closes the stream before moving the file. The callback must finish
     * any wrappers and must not retain the stream.
     *
     * @param action the operation writing the new contents
     * @return the target path
     * @throws AtomicMoveNotSupportedException if atomic moves are unavailable and required
     * @throws IOException                     if the callback, closing the stream or moving the file fails
     */
    public Path write(FailableConsumer<? super OutputStream, ? extends IOException> action) throws IOException {
        requireNonNull(action, "action");
        return writeAndGet(output -> {
            action.acceptOrThrow(output);
            return target;
        });
    }

    /**
     * Writes through a callback and returns its result only after the staged
     * output closes and the move succeeds. The callback must not retain the stream.
     *
     * @param action the operation producing the new contents and result
     * @param <R>    the type of the result
     * @return the callback result after successful replacement
     * @throws IOException if writing, closing or replacing the file fails
     */
    public <R> R writeAndGet(FailableFunction<? super OutputStream, ? extends R, ? extends IOException> action)
        throws IOException {
        requireNonNull(action, "action");
        return stage(temp -> {
            try (OutputStream output = Files.newOutputStream(temp)) {
                return action.applyOrThrow(output);
            }
        });
    }

    private <R> R stage(FailableFunction<Path, R, IOException> write) throws IOException {
        if (Files.isDirectory(target, NOFOLLOW_LINKS)) {
            throw new FileSystemException(target.toString(), null, "Target is a directory");
        }
        Path directory = Files.createDirectories(target.toAbsolutePath().getParent());
        Path temp = Files.createTempFile(directory, ".pcommon-", ".tmp");
        try {
            R result = write.applyOrThrow(temp);
            moveIntoPlace(temp);
            return result;
        } catch (IOException | RuntimeException | Error failure) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException | RuntimeException cleanup) {
                failure.addSuppressed(cleanup);
            }
            throw failure;
        }
    }

    void moveIntoPlace(Path staged) throws IOException {
        try {
            Files.move(staged, target, ATOMIC_MOVE, REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException | FileAlreadyExistsException unsupported) {
            // A directory may have appeared while the callback was writing.
            if (!allowFallback || Files.isDirectory(target, NOFOLLOW_LINKS)) throw unsupported;
            Files.move(staged, target, REPLACE_EXISTING);
        }
    }
}
