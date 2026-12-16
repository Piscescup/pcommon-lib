package io.github.piscescup.pcommon.io.watch;

import java.nio.file.Path;

import static java.util.Objects.requireNonNull;

/**
 * An individual change observed between two snapshots of a query.
 *
 * @param type the transition
 * @param path the changed key resolved against the query root, which may be relative
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public record FileChangeEvent(FileChangeType type, Path path) {
    /**
     * Validates the type and path.
     */
    public FileChangeEvent {
        requireNonNull(type, "type");
        requireNonNull(path, "path");
    }
}
