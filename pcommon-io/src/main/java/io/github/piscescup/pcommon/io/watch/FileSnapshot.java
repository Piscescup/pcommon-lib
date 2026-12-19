package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.io.file.FileChecksums;
import io.github.piscescup.pcommon.io.file.FileInfo;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;

import static java.util.Objects.requireNonNull;

/**
 * Immutable snapshot combining an entry's {@link FileInfo} metadata with an
 * optional SHA-256 content digest.
 *
 * <p>Both {@code info} and {@code sha256} must be non-null (otherwise
 * {@link NullPointerException} is thrown). {@link #read(Path, SnapshotMode)}
 * inspects the path without following a final symbolic link and computes a
 * lower-case SHA-256 hex digest only for regular files under
 * {@link SnapshotMode#SHA_256}; other entry types or {@link SnapshotMode#METADATA}
 * leave {@code sha256} empty. Because attribute inspection and digest
 * calculation perform separate reads, concurrent modification of a file can
 * produce metadata and a digest from different points in time.
 *
 * <p>{@link #sameState(FileSnapshot)} compares entry types independently of
 * path. If either snapshot has a digest, the {@link Optional} digests are
 * compared directly—so a digest present on only one side is a mismatch, and
 * two digests take precedence over size and modification time. Otherwise,
 * logical size and last modification time are compared.
 *
 * <p>Instances are immutable and thread-safe when the underlying
 * {@link FileInfo} is immutable.
 *
 * <pre>{@code
 * FileSnapshot before = FileSnapshot.read(path, SnapshotMode.SHA_256);
 * // later:
 * FileSnapshot after = FileSnapshot.read(path, SnapshotMode.SHA_256);
 * boolean changed = !before.sameState(after);
 * }</pre>
 *
 * @param info   the metadata recorded for the entry
 * @param sha256 the lower-case SHA-256 hex digest, empty for metadata-only entries
 * @see SnapshotMode
 * @see DirectorySnapshot
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record FileSnapshot(FileInfo info, Optional<String> sha256) {
    /**
     * Validates the required values.
     */
    public FileSnapshot {
        requireNonNull(info, "info");
        requireNonNull(sha256, "sha256");
    }

    /**
     * Reads the entry without following a final symbolic link.
     *
     * @param path the entry to inspect
     * @param mode the comparison policy
     * @return the captured file state
     * @throws IOException if inspection or reading fails
     */
    public static FileSnapshot read(Path path, SnapshotMode mode) throws IOException {
        requireNonNull(mode, "mode");
        return capture(FileInfo.read(path), mode);
    }

    static FileSnapshot capture(FileInfo info, SnapshotMode mode) throws IOException {
        if (requireNonNull(mode, "mode") == SnapshotMode.SHA_256 && info.regularFile()) {
            return new FileSnapshot(info, Optional.of(FileChecksums.sha256(info.path())));
        }
        return new FileSnapshot(info, Optional.empty());
    }

    /**
     * Compares state independently of the entry path. Two digests take
     * precedence over timestamps. A digest on just one side is a mismatch.
     *
     * @param other the entry to compare
     * @return whether the captured states match
     */
    public boolean sameState(FileSnapshot other) {
        if (info.directory() != other.info.directory() || info.symbolicLink() != other.info.symbolicLink()
            || info.regularFile() != other.info.regularFile()) {
            return false;
        }
        if (sha256.isPresent() || other.sha256.isPresent()) return sha256.equals(other.sha256);
        return info.size().equals(other.info.size()) && info.lastModifiedTime().equals(other.info.lastModifiedTime());
    }
}
