package io.github.piscescup.pcommon.io.watch;

import io.github.piscescup.pcommon.contract.diff.Difference;

import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import static java.util.Objects.requireNonNull;

/**
 * Disjoint, immutable path changes between two query snapshots. Paths are
 * relative to the query root. Entries entering or leaving a filter count as
 * creations or deletions. Renaming normally yields a deletion and a creation.
 *
 * @param created  keys present only in the later snapshot
 * @param modified keys with different captured states
 * @param deleted  keys present only in the earlier snapshot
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
