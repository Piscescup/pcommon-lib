package io.github.piscescup.pcommon.io.watch;

import java.nio.file.Path;

import static java.util.Objects.requireNonNull;

/**
 * Immutable representation of an individual change observed between two
 * snapshots of a query.
 *
 * <p>Both {@code type} and {@code path} must be non-null (otherwise
 * {@link NullPointerException} is thrown). When emitted by {@link FileWatcher},
 * {@code path} is resolved against the query root, so it is relative if the
 * root is relative and absolute if the root is absolute.
 *
 * <p>Instances are immutable and thread-safe when the underlying {@link Path}
 * implementation is immutable.
 *
 * <pre>{@code
 * try (var watcher = FileWatcher.builder().directory(dir).recursive()
 *         .onChange(event -> System.out.println(event.type() + " " + event.path()))
 *         .start()) {
 *     // process events while active
 * }
 * }</pre>
 *
 * @param type the transition
 * @param path the changed key resolved against the query root, which may be relative
 * @see FileChangeType
 * @see FileChangeListener
 * @see FileWatcher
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
