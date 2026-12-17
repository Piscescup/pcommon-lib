package io.github.piscescup.pcommon.io.support;

import java.io.IOException;
import java.net.URI;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileAttributeView;
import java.nio.file.attribute.UserPrincipalLookupService;
import java.nio.file.spi.FileSystemProvider;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A per-test view of a temporary directory. Tests override just the NIO call that should fail.
 * Paths returned by directory iteration and resolution stay on the same provider. Nothing is
 * registered globally, so independent tests can inject different failures concurrently.
 */
public class FaultFileSystem extends FileSystemProvider {
    private final Path root;
    private final FileSystem local;
    private final FileSystem view = new View();

    public FaultFileSystem(Path root) {
        this.root = root.toAbsolutePath().normalize();
        local = root.getFileSystem();
    }

    public final Path wrap(Path path) {
        if (path == null) return null;
        if (path.getFileSystem() != local) throw new ProviderMismatchException();
        return new WrappedPath(this, path);
    }

    protected final Path unwrap(Path path) {
        if (path instanceof WrappedPath(FaultFileSystem owner, Path raw) && owner == this) return raw;
        throw new ProviderMismatchException();
    }

    private Path insideTempDirectory(Path path) {
        Path raw = unwrap(path);
        if (!raw.toAbsolutePath().normalize().startsWith(root)) {
            throw new AssertionError("Operation outside the test directory: " + raw);
        }
        return raw;
    }

    @Override
    public SeekableByteChannel newByteChannel(Path path, Set<? extends OpenOption> options, FileAttribute<?>... attrs)
        throws IOException {
        return Files.newByteChannel(insideTempDirectory(path), options, attrs);
    }

    @Override
    public DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter)
        throws IOException {
        var entries = Files.newDirectoryStream(insideTempDirectory(dir), p -> filter.accept(wrap(p)));
        return new DirectoryStream<>() {
            @Override
            public Iterator<Path> iterator() {
                var source = entries.iterator();
                return new Iterator<>() {
                    @Override
                    public boolean hasNext() {
                        return source.hasNext();
                    }

                    @Override
                    public Path next() {
                        return wrap(source.next());
                    }
                };
            }

            @Override
            public void close() throws IOException {
                entries.close();
            }
        };
    }

    @Override
    public void createDirectory(Path dir, FileAttribute<?>... attrs) throws IOException {
        Files.createDirectory(insideTempDirectory(dir), attrs);
    }

    @Override
    public void delete(Path path) throws IOException {
        Files.delete(insideTempDirectory(path));
    }

    @Override
    public void checkAccess(Path path, AccessMode... modes) throws IOException {
        local.provider().checkAccess(unwrap(path), modes);
    }

    @Override
    public <A extends BasicFileAttributes> A readAttributes(Path path, Class<A> type, LinkOption... options)
        throws IOException {
        return Files.readAttributes(unwrap(path), type, options);
    }

    @Override
    public <V extends FileAttributeView> V getFileAttributeView(Path path, Class<V> type, LinkOption... options) {
        return Files.getFileAttributeView(insideTempDirectory(path), type, options);
    }

    @Override
    public Map<String, Object> readAttributes(Path path, String names, LinkOption... options) throws IOException {
        return Files.readAttributes(unwrap(path), names, options);
    }

    @Override
    public void setAttribute(Path path, String attribute, Object value, LinkOption... options) throws IOException {
        Files.setAttribute(insideTempDirectory(path), attribute, value, options);
    }

    @Override
    public void copy(Path source, Path target, CopyOption... options) throws IOException {
        Files.copy(insideTempDirectory(source), insideTempDirectory(target), options);
    }

    @Override
    public void move(Path source, Path target, CopyOption... options) throws IOException {
        Files.move(insideTempDirectory(source), insideTempDirectory(target), options);
    }

    @Override
    public boolean isSameFile(Path first, Path second) throws IOException {
        return Files.isSameFile(unwrap(first), unwrap(second));
    }

    protected Path realPath(Path path, LinkOption... options) throws IOException {
        return wrap(unwrap(path).toRealPath(options));
    }

    protected Path absolutePath(Path path) {
        return wrap(unwrap(path).toAbsolutePath());
    }

    protected Path parse(String first, String... more) {
        return wrap(local.getPath(first, more));
    }

    protected WatchService watchService() throws IOException {
        return local.newWatchService();
    }

    protected WatchKey register(Path path, WatchService service, WatchEvent.Kind<?>[] events,
                                WatchEvent.Modifier... modifiers) throws IOException {
        return insideTempDirectory(path).register(service, events, modifiers);
    }

    @Override
    public String getScheme() {
        return "test";
    }

    @Override
    public boolean isHidden(Path path) throws IOException {
        return Files.isHidden(unwrap(path));
    }

    @Override
    public FileStore getFileStore(Path path) throws IOException {
        return Files.getFileStore(unwrap(path));
    }

    @Override
    public FileSystem getFileSystem(URI uri) {
        return view;
    }

    @Override
    public Path getPath(URI uri) {
        throw new UnsupportedOperationException();
    }

    @Override
    public FileSystem newFileSystem(URI uri, Map<String, ?> env) {
        throw new UnsupportedOperationException();
    }

    private final class View extends FileSystem {
        @Override
        public FileSystemProvider provider() {
            return FaultFileSystem.this;
        }

        @Override
        public Path getPath(String first, String... more) {
            return parse(first, more);
        }

        @Override
        public String getSeparator() {
            return local.getSeparator();
        }

        @Override
        public boolean isReadOnly() {
            return local.isReadOnly();
        }

        @Override
        public boolean isOpen() {
            return local.isOpen();
        }

        @Override
        public void close() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Iterable<Path> getRootDirectories() {
            return List.of(wrap(root.getRoot()));
        }

        @Override
        public Iterable<FileStore> getFileStores() {
            return local.getFileStores();
        }

        @Override
        public Set<String> supportedFileAttributeViews() {
            return local.supportedFileAttributeViews();
        }

        @Override
        public PathMatcher getPathMatcher(String pattern) {
            var matcher = local.getPathMatcher(pattern);
            return path -> matcher.matches(unwrap(path));
        }

        @Override
        public UserPrincipalLookupService getUserPrincipalLookupService() {
            return local.getUserPrincipalLookupService();
        }

        @Override
        public WatchService newWatchService() throws IOException {
            return watchService();
        }
    }

    private record WrappedPath(FaultFileSystem owner, Path raw) implements Path {
        @Override
        public FileSystem getFileSystem() {
            return owner.view;
        }

        @Override
        public boolean isAbsolute() {
            return raw.isAbsolute();
        }

        @Override
        public Path getRoot() {
            return owner.wrap(raw.getRoot());
        }

        @Override
        public Path getFileName() {
            return owner.wrap(raw.getFileName());
        }

        @Override
        public Path getParent() {
            return owner.wrap(raw.getParent());
        }

        @Override
        public int getNameCount() {
            return raw.getNameCount();
        }

        @Override
        public Path getName(int index) {
            return owner.wrap(raw.getName(index));
        }

        @Override
        public Path subpath(int from, int to) {
            return owner.wrap(raw.subpath(from, to));
        }

        @Override
        public boolean startsWith(Path other) {
            return raw.startsWith(owner.unwrap(other));
        }

        @Override
        public boolean endsWith(Path other) {
            return raw.endsWith(owner.unwrap(other));
        }

        @Override
        public Path normalize() {
            return owner.wrap(raw.normalize());
        }

        @Override
        public Path resolve(Path other) {
            return owner.wrap(raw.resolve(owner.unwrap(other)));
        }

        @Override
        public Path relativize(Path other) {
            return owner.wrap(raw.relativize(owner.unwrap(other)));
        }

        @Override
        public URI toUri() {
            return raw.toUri();
        }

        @Override
        public Path toAbsolutePath() {
            return owner.absolutePath(this);
        }

        @Override
        public Path toRealPath(LinkOption... options) throws IOException {
            return owner.realPath(this, options);
        }

        @Override
        public int compareTo(Path other) {
            return raw.compareTo(owner.unwrap(other));
        }

        @Override
        public String toString() {
            return raw.toString();
        }

        @Override
        public WatchKey register(WatchService service, WatchEvent.Kind<?>[] events,
                                 WatchEvent.Modifier... modifiers) throws IOException {
            return owner.register(this, service, events, modifiers);
        }
    }
}
