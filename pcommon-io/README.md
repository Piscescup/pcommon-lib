# pcommon-io

Comprehensive Java 25 I/O toolkit covering bounded reads and atomic writes, exact byte-size arithmetic and formatting,
path/filename/classpath utilities, file queries and statistics, verified transfers and file splitting, directory
snapshots/comparison/watching/synchronization, stream decorators and adapters, and BOM/line/reverse/tail text readers.

## Features

- **Bounded file & resource I/O (`FileUtils`, `AtomicFileWriter`, `ResourceUtils`, `TempFile`, `TempDirectory`)**:
  Byte-limited reads throwing `SizeLimitExceededException`, same-directory staged atomic writes, classpath reads without
  URL-to-path conversion, and auto-cleaning temporary files/directories.
- **Exact byte sizes (`size`)**: `DataSize` (`parse("1.5 KiB")` vs `parse("1.5 KB")`, overflow-checked arithmetic),
  `DataUnit` (IEC binary and SI decimal units), and `DataSizeFormatter`.
- **Path & filename utilities (`FilenameUtils`, `PathUtils`)**: Cross-platform lexical operations, dot-file and compound
  extension handling, `isSubPath`, `commonAncestor`, `replaceExtension`, `appendSuffix`, and safe relative resolution.
- **File queries, signatures & statistics (`file`)**: Reusable `FileQuery` with filtering (size, time, extension,
  `FileSignature`/magic number, `filterIO`), `FileStatistics`, `FileCollectors`, and `FileChecksums` (`sha256`,
  `sha512`, `crc32`, custom `digest`).
- **Verified transfers & splitting (`transfer`)**: `CopyOptions` (buffer size, byte limit, digest
  computation/verification, progress callbacks, cancellation), range copies, `FileSplitter`, and `FileMerger`.
- **Snapshots, watching & synchronization (`watch`, `sync`)**: `DirectorySnapshot` (`SnapshotMode.CONTENT` /
  `METADATA`), `before.diff(after)`, cross-directory `DirectoryComparison`, `FileWatcher`, and `DirectorySynchronizer`
  with dry-run previews.
- **Stream adapters & decorators (`IOUtils`, `stream`)**: Strict cross-buffer `ReaderInputStream`/`WriterOutputStream`,
  `Bounded*`, `Counting*`, `CloseShield*`, `ObservableInputStream`, `PeekableInputStream`, `RateLimited*`, `Tee*`,
  `ThresholdOutputStream`, `ReplayableInput`, and `NullInputStream`.
- **Text & log readers (`reader`)**: `BomReader`/`ByteOrderMark`, numbered/length-bounded `LineReader`, backward
  `ReverseLineReader`, and incremental `FileTailer`.

## Installation

> Version `1.0.0` targets **JDK 25**. To build from source, run `mvn clean install` from the
> repository root to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-io</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-io:1.0.0")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules (compile/runtime)**:
    - `io.github.piscescup:pcommon-lang` — `Range<T>` and validation.
    - `io.github.piscescup:pcommon-contract` — `Snapshotable`, `Diffable`, `Difference`, `StatisticsProvider`.
    - `io.github.piscescup:pcommon-function` — `Failable*` callbacks for `AtomicFileWriter` and `FileQuery.filterIO`.
- **Third-party runtime dependencies**: None.

## Quick Start

Atomically update a configuration file and read it back with a strict byte limit:

```java
import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import java.io.IOException;
import java.nio.file.Path;

Path config = Path.of("config", "app.properties");
FileUtils.writeAtomically(config, "port=8080");
String text = FileUtils.readUtf8(config, DataSize.ofKibibytes(4));
```

## Examples

*(Examples below assume the enclosing method declares `throws IOException` and that referenced paths or streams are
provided by the caller.)*

### Data Sizes, Filenames, Paths & Classpath Resources

```java
import io.github.piscescup.pcommon.io.FilenameUtils;
import io.github.piscescup.pcommon.io.PathUtils;
import io.github.piscescup.pcommon.io.ResourceUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.size.DataSizeFormatter;
import java.nio.file.Path;

// Exact IEC binary vs SI decimal parsing and display formatting
DataSize binary = DataSize.parse("1.5 KiB");  // 1536 bytes
DataSize decimal = DataSize.parse("1.5 KB");  // 1500 bytes
DataSizeFormatter.binary().format(binary);    // "1.50 KiB"
DataSizeFormatter.builder().decimal().precision(1).build().format(binary); // "1.5 KB"

// Cross-platform lexical filename operations (leading dots belong to the filename)
FilenameUtils.extensions("dir.v1/archive.tar.gz"); // ["tar", "gz"]
FilenameUtils.baseName("dir.v1/archive.tar.gz");   // "archive.tar"
FilenameUtils.extension(".gitignore");             // ""
FilenameUtils.extension(".env.local");             // "local"

// Lexical Path helpers (do not touch the filesystem or resolve symlinks)
Path file = Path.of("config", "app.json");
PathUtils.replaceExtension(file, "yaml");          // config/app.yaml
PathUtils.appendSuffix(file, "-backup");           // config/app-backup.json
PathUtils.isSubPath(Path.of("config"), file);      // true

// Bounded classpath resource reading (closes the stream automatically)
String license = ResourceUtils.readUtf8("/META-INF/LICENSE", DataSize.ofKibibytes(64));
```

### Atomic Writes & Auto-Cleaning Temporary Storage

```java
import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.file.AtomicFileWriter;
import io.github.piscescup.pcommon.io.file.TempDirectory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

try (var temp = TempDirectory.create("pcommon-")) {
    Path target = temp.resolve("settings.conf"); // rejects path traversal ("..")
    AtomicFileWriter.to(target)
            .charset(StandardCharsets.UTF_8)
            .allowNonAtomicFallback()
            .write("mode=prod\n");

    String content = FileUtils.readUtf8(target);
} // directory and contents deleted automatically without following symlinks
```

- `FileUtils.writeAtomically` and `AtomicFileWriter` create parent directories on demand, stage into a temporary file in
  the same directory, and request `ATOMIC_MOVE`. By default, filesystems that do not support atomic moves throw
  `AtomicMoveNotSupportedException`; opt in to a regular replacing move with `.allowNonAtomicFallback()`.

### File Queries, Content Signatures & Statistics

```java
import io.github.piscescup.pcommon.contract.StatisticsProvider;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.file.FileSignature;
import io.github.piscescup.pcommon.io.file.FileStatistics;

import java.io.IOException;
import java.nio.file.Path;

var sources = FileQuery.from(Path.of("src"))
    .recursive()
    .excludeDirectory("target", ".git")
    .filesOnly()
    .extension("java");

StatisticsProvider<FileStatistics, IOException> live = sources;
StatisticsProvider<FileStatistics, RuntimeException> captured = sources.snapshot();

FileStatistics current = live.statistics();
FileStatistics previous = captured.statistics();
System.out.println(current.totalSize());
current.largestFile().ifPresent(file -> System.out.println(file.path()));

// Group statistics by case-sensitive extension ("" for extensionless files)
var byExt = sources.statisticsByExtension();

// Content-based filtering using built-in signatures or hex magic numbers
var assets = FileQuery.from(Path.of("assets")).recursive().filesOnly();
var pngs = assets.matchesSignature(FileSignature.PNG).list();
var classes = assets.magicNumber("CAFEBABE").list();
var waves = assets.magicNumber("52494646")
    .matchesSignature(FileSignature.ofHex(8, "57415645"))
    .list();
```

- `FileQuery` inspects direct children by default; call `recursive()` to traverse subdirectories and
  `excludeDirectory(...)` to prune entire subtrees. Queries never follow symbolic links and exclude the root directory
  itself.
- Windows directory junctions are special entries. Queries and size calculations skip their contents. Recursive deletion
  removes the junction itself. Recursive copying and synchronization reject junctions at the root or inside the tree.
- `FileQuery` is reusable: each terminal call (`list()`, `forEach(...)`, `collect(...)`, `statistics()`, `snapshot()`)
  re-scans the filesystem and closes resources automatically. Always wrap `stream()` in try-with-resources.
- Put cheap filters (name, extension, size) before `matchesSignature`, `magicNumber`, or `filterIO`; filters
  short-circuit in registration order.
- `FileCollectors.summarizingFiles()` and `FileCollectors.summarizingByExtension()` can also collect any existing
  `Stream<FileInfo>`.

### Verified Copying, Range Copying, Splitting & Merging

```java
import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.file.FileChecksums;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.transfer.CopyOptions;
import io.github.piscescup.pcommon.io.transfer.FileMerger;
import io.github.piscescup.pcommon.io.transfer.FileSplitter;

import java.nio.file.Path;

Path source = Path.of("data.bin");
var options = CopyOptions.builder()
    .bufferSize(DataSize.ofKibibytes(64))
    .digest("SHA-256")
    .onProgress(progress -> System.out.println(progress.transferred()))
    .build();

var result = FileUtils.copy(source, Path.of("backup/data.bin"), options);
String sha256 = result.digest().orElseThrow();

// Split into .part000001, .part000002, ... and merge back atomically
var parts = FileSplitter.split(source, Path.of("parts"), DataSize.ofMebibytes(8));
Path merged = FileMerger.merge(parts, Path.of("restored.bin"));
boolean identical = sha256.equals(FileChecksums.sha256(merged));
```

- When you already have an expected hash, use `CopyOptions.builder().verifySha256(expectedHash).build()`.
  `FileUtils.copy` verifies the digest before atomically replacing the target file; `IOUtils.copy` writes directly to
  the caller's `OutputStream`, so written bytes remain on verification failure. `FileChecksums` also provides `sha512`,
  `crc32`, and `digest(path, algorithm)`.
- `CopyOptions.Builder` also supports `.maxSize(limit)` and `.cancelWhen(BooleanSupplier)`.

| Read / Copy Mode                                      | Behavior at Limit                                                                                                                                                                                           |
|-------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `FileUtils.copyRange(source, target, offset, length)` | Copies up to `length` starting at byte `offset`; shorter sources copy the remaining bytes                                                                                                                   |
| `IOUtils.copyRange(input, output, offset, length)`    | Discards `offset` bytes from current position, copies up to `length`, leaves subsequent bytes unread. A normal end before the offset returns zero. Source errors such as a truncated GZIP stream propagate. |
| `CopyOptions.builder().maxSize(limit)`                | Accepts data up to exactly `limit`; reads one extra byte to detect overflow and throws `SizeLimitExceededException`                                                                                         |

- `FileSplitter.split` numbers parts starting at `.part000001`, returns an empty list for an empty file, refuses to
  overwrite existing part files, and cleans up created parts on failure. `FileMerger.merge` merges strictly in list
  order and writes via atomic replacement.

### ZIP Archives

```java
import io.github.piscescup.pcommon.io.archive.ZipArchiver;
import io.github.piscescup.pcommon.io.archive.ZipExtractor;
import io.github.piscescup.pcommon.io.file.FileQuery;
import java.nio.file.Path;

Path source = Path.of("source");
Path archive = source.resolve("backup/out.zip");
ZipArchiver.builder().build().archive(FileQuery.from(source).recursive(), archive);
ZipExtractor.builder().build().extract(archive, Path.of("restored"));
```

The query skips the output archive on repeated runs. Other selected files in `backup` remain part of the archive.
To omit that entire directory, use `excludeDirectory("backup")`. Extraction verifies all entries before publishing
them. An existing destination hosts its own temporary directory, so its parent can be read-only. Files move into
place individually in existing directories and on ZIP filesystems.

### Directory Snapshots, Comparison, Watching & Synchronization

```java
import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.sync.DirectoryComparison;
import io.github.piscescup.pcommon.io.sync.DirectorySynchronizer;
import io.github.piscescup.pcommon.io.sync.SyncOptions;

import java.nio.file.Path;

// 1. Compare two snapshots of the same directory
var configs = FileQuery.from(Path.of("config"))
        .recursive()
        .excludeDirectory("target")
        .filesOnly()
        .extension("yaml");
var before = configs.snapshot();
FileUtils.writeAtomically(configs.root().resolve("app.yaml"), "port: 8080");
Difference<Path> changes = before.diff(configs.snapshot());
changes.created(); // [app.yaml]

// 2. Preview and execute one-way synchronization
Path sourceDir = Path.of("config");
Path backupDir = Path.of("backup/config");
var preview = DirectorySynchronizer.sync(sourceDir, backupDir,
        SyncOptions.builder().dryRun(true).build());
System.out.println(preview.changes().created());
System.out.println(preview.changes().modified());

// Perform actual sync (re-scans directories; preserves target-only files by default)
DirectorySynchronizer.sync(sourceDir, backupDir);

// Inspect entries unique to the backup directory
var diff = DirectoryComparison.compare(sourceDir, backupDir);
System.out.println(diff.onlyInRight());

// 3. Watch continuously using the same FileQuery filter
try (var watcher = configs.watch().onChanges(System.out::println).start()) {
    // keep open while watching
}
```

- `before.diff(after)` requires the same root directory and `SnapshotMode`. Cross-directory comparison uses
  `DirectoryComparison.compare(left, right)` (paths or filtered snapshots sharing the same mode).
- `FileChangeSet` implements `Difference<Path>`. Its `created()`, `modified()`, and `deleted()` methods return disjoint,
  read-only sets of relative paths. Use `var changes = before.diff(after)` to retain the concrete `Set<Path>` return
  types.
- Comparison and synchronization default to `SnapshotMode.CONTENT` (SHA-256); `SnapshotMode.METADATA` avoids reading
  file contents but can miss same-size, same-mtime edits.
- `DirectorySynchronizer` preserves target-only entries by default. Enable `deleteExtraneous(true)` to remove extra
  entries deepest-first after copying. Individual files update atomically. Earlier updates remain visible if
  synchronization fails.
- Directory links above either root are resolved before checking for overlapping trees, including when the target is
  missing. Both preview and execution reject links at the roots or within either tree, special files and file/directory
  conflicts.

### Stream Adapters & Decorators

```java
import io.github.piscescup.pcommon.io.IOUtils;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.stream.ReplayableInput;

import java.io.StringReader;
import java.io.StringWriter;

import static java.nio.charset.StandardCharsets.UTF_8;

var sink = new StringWriter();
try (var encoded = IOUtils.asInputStream(new StringReader("Hello 🌊"), UTF_8);
     var replayable = ReplayableInput.builder()
             .memoryThreshold(DataSize.ofMebibytes(8))
             .maxSize(DataSize.ofMebibytes(32))
             .capture(encoded);
     var firstRead = replayable.openStream();
     var decoded = IOUtils.asOutputStream(sink, UTF_8)) {
    firstRead.transferTo(decoded);
}
```

- **Charset adapters**: `ReaderInputStream` and `WriterOutputStream` handle multi-byte characters and surrogate pairs
  strictly across buffer boundaries (`flush()` retains trailing incomplete sequences; `close()` validates completion and
  closes the wrapped stream).
- **Splitting & observing**: `TeeInputStream`/`TeeOutputStream`/`TeeReader`/`TeeWriter` mirror data to a branch;
  `ObservableInputStream.builder(in).observe(observer).build()` notifies multiple observers (copy the buffer inside
  `onRead` if retaining it; skipped bytes do not trigger `onRead`, and early close does not trigger `onComplete`).
- **Limiting, counting, peeking & shielding**: `BoundedInputStream`/`BoundedOutputStream`, `CountingInputStream`/
  `CountingOutputStream`, `CloseShieldInputStream`/`CloseShieldOutputStream`, `PeekableInputStream`,
  `RateLimitedInputStream`/`RateLimitedOutputStream`, `ThresholdOutputStream`, `ReplayableInput` (spills to temp file
  past threshold; close all opened streams before closing `ReplayableInput`), and `NullInputStream`.

### BOM, Numbered Line, Reverse & Tail Readers

```java
import io.github.piscescup.pcommon.io.reader.BomReader;
import io.github.piscescup.pcommon.io.reader.FileTailer;
import io.github.piscescup.pcommon.io.reader.Line;
import io.github.piscescup.pcommon.io.reader.LineReader;
import io.github.piscescup.pcommon.io.reader.ReverseLineReader;

import java.nio.file.Path;
import java.util.List;

Path log = Path.of("app.log");

// Strip leading UTF-8/UTF-16/UTF-32 BOM automatically
try (var bom = BomReader.open(log)) {
    System.out.println("Detected charset: " + bom.charset());
}

// Stream 1-based numbered lines with optional blank skipping and max line length
try (var lines = LineReader.builder().skipBlankLines().maxLineLength(8192).open(log)) {
    List<Line> errors = lines.stream()
            .filter(line -> line.content().contains("ERROR"))
            .toList();
}

// Read the last 20 lines newest-first
try (var reverse = ReverseLineReader.open(log)) {
    List<String> newestFirst = reverse.readLines(20);
}

// Poll or follow appended log lines (handles truncation/rotation)
try (var tailer = FileTailer.builder().startAtEnd().open(log)) {
    tailer.poll(System.out::println); // only emits completed lines
}
```

- `FileTailer.poll(...)` holds back an incomplete trailing line until its line terminator arrives. With `startAtEnd()`,
  the existing file must end at a character boundary. The tailer preserves UTF-16 and UTF-32 byte order and recognizes a
  CRLF split across that boundary. For encodings outside `StandardCharsets`, such as ISO-2022-JP, opening the tailer
  reads the existing bytes once in bounded chunks to restore decoder state.
  For continuous tailing, call `follow(...)` and stop it by calling `close()` from another thread.

## Package Overview

| Package                                    | Key Types                                                                                                                                                                                                                 | Purpose                                                                        |
|--------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------|
| `io.github.piscescup.pcommon.io`           | `FileUtils`, `IOUtils`, `FilenameUtils`, `PathUtils`, `ResourceUtils`                                                                                                                                                     | High-level file, stream, lexical filename/path, and classpath helpers          |
| `io.github.piscescup.pcommon.io.size`      | `DataSize`, `DataUnit`, `DataSizeFormatter`                                                                                                                                                                               | Nonnegative byte-count arithmetic, parsing, and display formatting             |
| `io.github.piscescup.pcommon.io.file`      | `FileQuery`, `FileInfo`, `FileStatistics`, `FileCollectors`, `FileSignature`, `FileChecksums`, `AtomicFileWriter`, `TempFile`, `TempDirectory`                                                                            | Querying, stats, magic-number matching, checksums, atomic writes, temp storage |
| `io.github.piscescup.pcommon.io.transfer`  | `CopyOptions`, `CopyProgress`, `CopyResult`, `ProgressListener`, `FileSplitter`, `FileMerger`                                                                                                                             | Progress-tracked verified copies, splitting, and merging                       |
| `io.github.piscescup.pcommon.io.watch`     | `DirectorySnapshot`, `FileSnapshot`, `SnapshotMode`, `FileWatcher`, `FileChangeSet`, `FileChangeEvent`, `FileChangeListener`, `FileChangeType`                                                                            | Snapshots, snapshot diffing, and filtered directory watching                   |
| `io.github.piscescup.pcommon.io.sync`      | `DirectoryComparison`, `DirectorySynchronizer`, `SyncOptions`, `SyncResult`                                                                                                                                               | Cross-directory comparison and dry-run/one-way synchronization                 |
| `io.github.piscescup.pcommon.io.stream`    | `Bounded*`, `Counting*`, `CloseShield*`, `ObservableInputStream`, `PeekableInputStream`, `RateLimited*`, `ReaderInputStream`, `WriterOutputStream`, `ReplayableInput`, `Tee*`, `ThresholdOutputStream`, `NullInputStream` | Stream decorators, adapters, throttling, and replayable buffering              |
| `io.github.piscescup.pcommon.io.reader`    | `BomReader`, `ByteOrderMark`, `LineReader`, `Line`, `ReverseLineReader`, `FileTailer`                                                                                                                                     | BOM detection, bounded numbered lines, reverse reading, and log tailing        |
| `io.github.piscescup.pcommon.io.exception` | `SizeLimitExceededException`, `LineTooLongException`                                                                                                                                                                      | Bounded-I/O limit exceptions                                                   |
