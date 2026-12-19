package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.contract.diff.Difference;

import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import static java.util.Objects.requireNonNull;

/**
 * Immutable, pairwise-disjoint sets of relative path changes between two query
 * snapshots.
 *
 * <p>All three sets are defensively copied into unmodifiable sets preserving
 * iteration order. Every set and path element must be non-null
 * ({@link NullPointerException}). Each path must be a nonempty, normalized
 * relative path without a root or leading {@code ..}, and the three sets must
 * not overlap ({@link IllegalArgumentException}).
 *
 * <p>Entries entering or leaving a query filter appear in {@code created} or
 * {@code deleted}, respectively, even if the underlying file did not change on
 * disk. Renaming a path normally produces a deletion of the old path and a
 * creation of the new path.
 *
 * <p>Instances are immutable and thread-safe when the contained {@link Path}
 * instances are immutable.
 *
 * <pre>{@code
 * FileChangeSet changes = before.diff(after);
 * if (changes.hasChanges()) {
 *     changes.created().forEach(path -> System.out.println("+ " + path));
 *     changes.modified().forEach(path -> System.out.println("~ " + path));
 *     changes.deleted().forEach(path -> System.out.println("- " + path));
 * }
 * }</pre>
 *
 * @param created  keys present only in the later snapshot
 * @param modified keys with different captured states
 * @param deleted  keys present only in the earlier snapshot
 * @see DirectorySnapshot#diff(DirectorySnapshot)
 * @see Difference
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record FileChangeSet(Set<Path> created, Set<Path> modified, Set<Path> deleted)
    implements Difference<Path> {
    /**
     * Copies the sets in iteration order.
     *
     * @throws IllegalArgumentException for overlapping sets or invalid relative paths
     */
    public FileChangeSet {
        created = copy(created);
        modified = copy(modified);
        deleted = copy(deleted);
        if (!Collections.disjoint(created, modified) || !Collections.disjoint(created, deleted)
            || !Collections.disjoint(modified, deleted)) {
            throw new IllegalArgumentException("Change sets must be disjoint");
        }
    }

    private static Set<Path> copy(Set<Path> paths) {
        var result = new LinkedHashSet<Path>();
        for (Path path : requireNonNull(paths, "paths")) {
            if (path.getRoot() != null || path.toString().isEmpty() || path.startsWith("..")
                || !path.equals(path.normalize())) {
                throw new IllegalArgumentException("Expected a normalized relative entry path");
            }
            result.add(path);
        }
        return Collections.unmodifiableSet(result);
    }
}
