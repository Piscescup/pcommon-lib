package io.github.piscescup.pcommon.io.sync;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.PathUtils;
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.transfer.CopyOptions;
import io.github.piscescup.pcommon.io.watch.FileChangeSet;
import io.github.piscescup.pcommon.io.watch.FileSnapshot;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.util.Objects.requireNonNull;

/**
 * Updates a destination tree from a separate source tree. By default only
 * missing and changed entries are written. Empty directories are included.
 * The source and destination must be stable for the duration of a call.
 * Directory links in the ancestors of either root are resolved before
 * testing for overlap. Links at the roots or inside either tree, overlapping
 * trees, special files and file/directory conflicts are rejected.
 *
 * <p>Each file is replaced atomically. The whole operation is not a
 * transaction. Earlier successful writes remain visible after a failure.
 * Extra entries are removed only when explicitly requested and only after
 * all copies succeed. No directory is recursively deleted.
 *
 * <pre>{@code
 * var preview = SyncOptions.builder().dryRun(true).build();
 * var plan = DirectorySynchronizer.sync(source, backup, preview);
 * var result = DirectorySynchronizer.sync(source, backup);
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class DirectorySynchronizer {
    private static final Predicate<Path> INCLUDE_ALL = _ -> true;

    private DirectorySynchronizer() {
    }

    /**
     * Copies missing and content-changed entries, keeping destination-only entries.
     *
     * @param source the existing source directory
     * @param target a separate destination directory, created if missing
     * @return the applied changes
     * @throws IOException if inspection, validation or an update fails
     */
    public static SyncResult sync(Path source, Path target) throws IOException {
        return sync(source, target, SyncOptions.builder().build());
    }

    /**
     * Compares complete trees and applies or previews a one-way update.
     * Copies preserve file modification times subject to destination precision.
     * In SHA-256 mode a copy must match the captured source digest before
     * replacement. A dry run creates no files or directories.
     *
     * @param source  the existing source directory
     * @param target  the destination directory, which cannot be a file system root
     * @param options the comparison, deletion and preview settings
     * @return applied or planned changes relative to the destination
     * @throws IOException if the trees overlap, contain unsupported entries or cannot be synchronized
     */
    public static SyncResult sync(Path source, Path target, SyncOptions options) throws IOException {
        return sync(source, target, options, INCLUDE_ALL);
    }

    /**
     * Selects entries by relative path, using destination file system semantics.
     * The same decision is used on both sides. As with {@link FileQuery#filter},
     * a rejected directory does not prevent selection of its descendants.
     * Required parents are created automatically. Excluded destination entries
     * and the ancestors needed to contain them survive deletion mode.
     *
     * <pre>{@code
     * DirectorySynchronizer.sync(source, backup, options,
     *     path -> !path.startsWith("cache") && !path.toString().endsWith(".tmp"));
     * }</pre>
     *
     * @param source  the existing source directory
     * @param target  the separate destination directory
     * @param options the comparison, deletion and preview settings
     * @param include selects a normalized relative path for synchronization
     * @return applied or planned changes relative to the destination
     * @throws IOException if a selected entry is unsupported or synchronization fails
     * @since 1.0.0
     */
    public static SyncResult sync(Path source, Path target, SyncOptions options,
                                  Predicate<? super Path> include) throws IOException {
        requireNonNull(options, "options");
        requireNonNull(include, "include");
        Path from = realDirectory(source);
        Path to = destination(target);
        if (from.getFileSystem() == to.getFileSystem() && (from.startsWith(to) || to.startsWith(from))) {
            throw new FileSystemException(source.toString(), target.toString(), "Directory trees overlap");
        }

        var selection = new Selection(to.getFileSystem(), include);
        var desired = selection.index(from, options, false);
        Map<Path, FileSnapshot> existing = Files.notExists(to, NOFOLLOW_LINKS) ? Map.of()
            : selection.index(to, options, true);
        selection.retainRequired(desired);
        if (!existing.isEmpty()) selection.retainRequired(existing);
        var comparison = DirectoryComparison.between(existing, desired);
        for (var path : comparison.modified()) {
            if (desired.get(path).info().directory() != existing.get(path).info().directory()) {
                throw new FileSystemException(path.toString(), null, "File/directory conflict");
            }
        }
        var deletions = new LinkedHashSet<Path>();
        if (options.deleteExtraneous()) {
            for (Path key : comparison.onlyInLeft()) {
                if (selection.deletable(key)) deletions.add(key);
            }
        }
        var changes = new FileChangeSet(comparison.onlyInRight(), comparison.modified(), deletions);
        if (options.dryRun()) return new SyncResult(changes, DataSize.ZERO, true);

        Files.createDirectories(to);
        var copied = DataSize.ZERO;
        // The source query visits each directory before its children.
        for (var entry : desired.entrySet()) {
            Path key = entry.getKey();
            if (comparison.unchanged().contains(key)) continue;
            Path destination = to.resolve(key);
            checkDestination(destination, existing.get(key));
            var state = entry.getValue();
            if (state.info().directory()) {
                Files.createDirectory(destination);
            } else {
                copied = copied.plus(copyFile(state, destination));
            }
        }

        var deepestFirst = Comparator.comparingInt(Path::getNameCount).reversed();
        for (var key : changes.deleted().stream().sorted(deepestFirst).toList()) {
            Path destination = to.resolve(key);
            checkDestination(destination, existing.get(key));
            Files.delete(destination);
        }
        return new SyncResult(changes, copied, false);
    }

    /**
     * Shares one selection decision per path and avoids hashing excluded
     * files. Directories stay available until both trees have been scanned.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    private static final class Selection {
        private final Path base;
        private final Predicate<? super Path> include;
        private final Map<Path, Boolean> decisions = new HashMap<>();
        private final Set<Path> required = new HashSet<>();
        private final Set<Path> protectedParents = new HashSet<>();

        Selection(FileSystem keys, Predicate<? super Path> include) {
            base = keys.getPath("");
            this.include = include;
        }

        Map<Path, FileSnapshot> index(Path root, SyncOptions options, boolean destination) throws IOException {
            var all = FileQuery.from(root).recursive();
            if (include == INCLUDE_ALL) return DirectoryComparison.index(all.snapshot(options.snapshotMode()), base.getFileSystem());
            var query = all.filterIO(info -> {
                Path key = PathUtils.resolveRelative(base, root.relativize(info.path()));
                boolean selected = decisions.computeIfAbsent(key, include::test);
                if (!selected && !destination) return info.directory();
                if (!selected && required.contains(key) && !info.directory()) {
                    throw new FileSystemException(key.toString(), null, "Excluded entry blocks a required directory");
                }
                if (selected) required.add(key);
                Set<Path> parents = selected ? required : protectedParents;
                for (var parent = key.getParent(); parent != null; parent = parent.getParent()) {
                    if (!parents.add(parent)) break;
                }
                return selected || info.directory();
            });
            return DirectoryComparison.index(query.snapshot(options.snapshotMode()), base.getFileSystem());
        }

        void retainRequired(Map<Path, FileSnapshot> entries) {
            if (include != INCLUDE_ALL) entries.keySet().retainAll(required);
        }

        boolean deletable(Path path) {
            return include == INCLUDE_ALL || (decisions.get(path) && !protectedParents.contains(path));
        }
    }

    private static DataSize copyFile(FileSnapshot state, Path destination) throws IOException {
        FileInfo info = state.info();
        if (!FileInfo.read(info.path()).regularFile()) {
            throw new FileSystemException(info.path().toString(), null, "Source file type changed");
        }
        var options = CopyOptions.builder();
        state.sha256().ifPresent(options::verifySha256);
        var result = FileUtils.copy(info.path(), destination, options.build());
        Files.setLastModifiedTime(destination, FileTime.from(info.lastModifiedTime()));
        return result.transferred();
    }

    private static Path realDirectory(Path path) throws IOException {
        if (!FileInfo.read(path).directory()) throw new NotDirectoryException(path.toString());
        return path.toRealPath();
    }

    private static Path destination(Path target) throws IOException {
        Path absolute = target.toAbsolutePath();
        Path ancestor = absolute;
        while (Files.notExists(ancestor, NOFOLLOW_LINKS)) {
            if (ancestor.getParent() == null) throw new NoSuchFileException(ancestor.toString());
            ancestor = ancestor.getParent();
        }
        Path path;
        if (absolute.equals(ancestor)) {
            path = realDirectory(ancestor);
        } else {
            if (!Files.isDirectory(ancestor)) throw new NotDirectoryException(ancestor.toString());
            path = ancestor.toRealPath();
            // Keep unresolved components literal. Normalizing through a missing
            // directory and ".." could select a different existing directory.
            Path missing = absolute.subpath(ancestor.getNameCount(), absolute.getNameCount());
            path = PathUtils.resolveRelative(path, missing);
        }
        if (path.getParent() == null) {
            throw new FileSystemException(target.toString(), null, "Cannot synchronize into a file system root");
        }
        return path;
    }

    private static void checkDestination(Path path, FileSnapshot previous) throws IOException {
        if (!path.getParent().equals(path.getParent().toRealPath())) {
            throw new FileSystemException(path.toString(), null, "Destination parent changed");
        }
        if (previous == null) {
            if (!Files.notExists(path, NOFOLLOW_LINKS)) throw new FileAlreadyExistsException(path.toString());
        } else {
            var actual = FileInfo.read(path);
            var expected = previous.info();
            // Removing children changes a directory's own size and timestamp.
            if (expected.directory() ? !actual.directory() : !actual.equals(expected)) {
                throw new FileSystemException(path.toString(), null, "Destination changed during synchronization");
            }
        }
    }
}
