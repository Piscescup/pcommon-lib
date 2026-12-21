package io.github.piscescup.pcommon.io.file;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.support.FaultFileSystem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryIteratorException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class DirectoryTraversalFailureTest {
    @TempDir
    Path root;

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void closesTheDirectoryWhenObtainingItsIteratorFails(boolean closeFails) {
        var opening = new IllegalStateException("cannot create iterator");
        var closing = new IOException("cannot close");
        var closed = new ArrayList<Path>();
        var fs = new FaultFileSystem(root) {
            @Override
            public DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter) {
                return new DirectoryStream<>() {
                    @Override
                    public Iterator<Path> iterator() {
                        throw opening;
                    }

                    @Override
                    public void close() throws IOException {
                        closed.add(unwrap(dir));
                        if (closeFails) throw closing;
                    }
                };
            }
        };
        var query = FileQuery.from(fs.wrap(root));
        assertSame(opening, assertThrows(IllegalStateException.class, query::stream));
        assertEquals(List.of(root), closed);
        assertArrayEquals(closeFails ? new Throwable[]{closing} : new Throwable[0], opening.getSuppressed());
    }

    @Test
    void aFailedDirectoryListingIsNotAnEmptyDirectory() throws IOException {
        var failure = new IOException("mount disconnected");
        var closed = new ArrayList<Path>();
        var fs = new FaultFileSystem(root) {
            @Override
            public DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter) {
                return new DirectoryStream<>() {
                    @Override
                    public Iterator<Path> iterator() {
                        return new Iterator<>() {
                            @Override
                            public boolean hasNext() {
                                throw new DirectoryIteratorException(failure);
                            }

                            @Override
                            public Path next() {
                                return fail("iteration must have stopped");
                            }
                        };
                    }

                    @Override
                    public void close() {
                        closed.add(unwrap(dir));
                    }
                };
            }
        };
        var path = fs.wrap(root);
        assertSame(failure, assertThrows(IOException.class, () -> FileUtils.isEmpty(path)));
        var query = FileQuery.from(path);
        assertSame(failure, assertThrows(IOException.class, query::list));
        try (var entries = query.stream()) {
            assertSame(failure, assertThrows(UncheckedIOException.class, entries::count).getCause());
        }
        assertEquals(List.of(root, root, root), closed);
    }

    @Test
    void earlyCloseReleasesEveryLevelAndReportsFailuresFromTheInsideOut() throws IOException {
        var child = Files.createDirectory(root.resolve("nested"));
        var item = Files.createFile(child.resolve("item"));
        var closed = new ArrayList<Path>();
        var fs = failingCloses(closed);
        var entries = FileQuery.from(fs.wrap(root)).recursive().filesOnly().stream();
        try (entries) {
            assertEquals(fs.wrap(item), entries.findFirst().orElseThrow().path());
            var failure = assertThrows(UncheckedIOException.class, entries::close).getCause();
            assertEquals(child.toString(), failure.getMessage());
            assertEquals(1, failure.getSuppressed().length);
            assertEquals(root.toString(), failure.getSuppressed()[0].getMessage());
        }
        assertEquals(List.of(child, root), closed);
    }

    @Test
    void unwrappingACheckedTerminalAvoidsSelfSuppression() throws IOException {
        Files.createFile(root.resolve("item"));
        var failure = new IOException("shared");
        var wrapper = new UncheckedIOException(failure);
        wrapper.addSuppressed(failure);
        var query = FileQuery.from(root).filterIO(_ -> { throw wrapper; });
        assertSame(failure, assertThrows(IOException.class, query::list));
        assertEquals(0, failure.getSuppressed().length);
    }

    @Test
    void traversalFailureKeepsTheCloseFailureAsASuppressedException() throws IOException {
        Files.createFile(root.resolve("item"));
        var closed = new ArrayList<Path>();
        var fs = failingCloses(closed);
        var failure = new IOException("filter");
        var query = FileQuery.from(fs.wrap(root)).filterIO(info -> {
            throw failure;
        });
        try (var entries = query.stream()) {
            var reported = assertThrows(UncheckedIOException.class, entries::findFirst);
            assertSame(failure, reported.getCause());
            assertEquals(1, reported.getSuppressed().length);
            var cleanup = assertInstanceOf(UncheckedIOException.class, reported.getSuppressed()[0]);
            assertEquals(root.toString(), cleanup.getCause().getMessage());
        }
        assertEquals(List.of(root), closed);
    }

    @ParameterizedTest
    @ValueSource(strings = {"collect", "list", "visit"})
    void checkedTerminalsRetainNestedCloseFailures(String terminal) throws IOException {
        var child = Files.createDirectory(root.resolve("nested"));
        Files.createFile(child.resolve("item"));
        var closed = new ArrayList<Path>();
        var fs = failingCloses(closed);
        var failure = new IOException("filter");
        var query = FileQuery.from(fs.wrap(root)).recursive().filesOnly().filterIO(_ -> {
            throw failure;
        });
        var reported = assertThrows(IOException.class, () -> {
            switch (terminal) {
                case "collect" -> query.collect(Collectors.counting());
                case "list" -> query.list();
                case "visit" -> query.visit(_ -> {}, _ -> {});
                default -> fail(terminal);
            }
        });
        assertSame(failure, reported);
        assertEquals(List.of(child, root), closed);
        assertEquals(1, failure.getSuppressed().length);
        var cleanup = assertInstanceOf(UncheckedIOException.class, failure.getSuppressed()[0]).getCause();
        assertEquals(child.toString(), cleanup.getMessage());
        assertEquals(root.toString(), cleanup.getSuppressed()[0].getMessage());
    }

    private FaultFileSystem failingCloses(List<Path> closed) {
        return new FaultFileSystem(root) {
            @Override
            public DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter)
                throws IOException {
                var entries = super.newDirectoryStream(dir, filter);
                return new DirectoryStream<>() {
                    @Override
                    public Iterator<Path> iterator() {
                        return entries.iterator();
                    }

                    @Override
                    public void close() throws IOException {
                        entries.close();
                        closed.add(unwrap(dir));
                        throw new IOException(dir.toString());
                    }
                };
            }
        };
    }
}
