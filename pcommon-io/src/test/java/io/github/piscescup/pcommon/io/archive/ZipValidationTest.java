package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static java.nio.ByteOrder.LITTLE_ENDIAN;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.zip.ZipEntry.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ZipValidationTest {
    @TempDir
    Path temp;

    private final ZipExtractor reader = ZipExtractor.builder().build();

    private Path archive(byte[] contents) throws IOException {
        return Files.write(temp.resolve("input.zip"), contents);
    }

    private static byte[] zip(String... pairs) throws IOException {
        var output = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(output)) {
            for (int i = 0; i < pairs.length; i += 2) {
                zip.putNextEntry(new ZipEntry(pairs[i]));
                zip.write(pairs[i + 1].getBytes(UTF_8));
                zip.closeEntry();
            }
        }
        return output.toByteArray();
    }

    private static ByteBuffer view(byte[] bytes) {
        return ByteBuffer.wrap(bytes).order(LITTLE_ENDIAN);
    }

    private static int directory(byte[] bytes) {
        return view(bytes).getInt(bytes.length - ENDHDR + ENDOFF);
    }

    private void reject(byte[] bytes) throws IOException {
        Path path = archive(bytes);
        Path target = temp.resolve("out");
        assertThrows(IOException.class, () -> reader.extract(path, target));
        assertTrue(Files.notExists(target));
    }

    @Test
    void rejectsUnsafeNamesDirectoryConflictsAndUnixSymlinks() throws IOException {
        for (String name : List.of("../escape", "a/../../escape", "/absolute", "//server/share", "a//b",
            "a/./b", "a/../b", "a\\b", "C:drive", "C:/file", "\\\\server\\path", "a:b", ".", "a. ", "a.", "a\u007fb",
            "NUL.txt", "con", "CoM1.log", "lpt²", "a\u0000b", "a\nb", "a*/b", "/", "bad//",
            "a/".repeat(129) + "x", "x".repeat(4097), "字".repeat(1400))) {
            reject(zip("good", "content", name, ""));
        }
        assertTrue(Files.notExists(temp.resolve("escape")));
        reject(zip("folder/", "not empty"));
        reject(zip("file/child", "x", "file", "y"));
        reject(zip("file", "x", "file/", ""));
        byte[] link = zip("symbolic", "../elsewhere");
        view(link).putInt(directory(link) + CENATX, 0120777 << 16);
        reject(link);
        byte[] regular = zip("目录/", "", "目录/文本.txt", "内容");
        int first = directory(regular);
        view(regular).putInt(first + CENATX, 0040755 << 16);
        view(regular).putInt(first + CENHDR + "目录/".getBytes(UTF_8).length + CENATX, 0100644 << 16);
        reader.extract(archive(regular), temp.resolve("accepted"));
        assertEquals("内容", Files.readString(temp.resolve("accepted/目录/文本.txt")));
    }

    @Test
    void appliesPortableNameChecksOnFileSystemsThatAllowWindowsReservedCharacters() throws IOException {
        try (var fs = FileSystems.newFileSystem(archive(zip("safe", "")))) {
            var root = fs.getPath("/destination");
            for (String name : List.of("bad ", "a /file", "a*/file", "a?b", "a|b", "a<b", "a>b", "a\"b")) {
                assertThrows(IOException.class, () -> ZipPaths.resolve(root, name), name);
            }
            assertEquals(root.resolve("dir/file.txt"), ZipPaths.resolve(root, "dir/file.txt"));
        }
    }

    @Test
    void verifiesTheChecksumEvenForAnEmptyStoredEntry() throws IOException {
        var output = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(output)) {
            var entry = new ZipEntry("empty");
            entry.setMethod(STORED);
            entry.setSize(0);
            entry.setCrc(0);
            zip.putNextEntry(entry);
        }
        var data = output.toByteArray();
        reader.extract(archive(data), temp.resolve("valid"));
        assertEquals(0, Files.size(temp.resolve("valid/empty")));
        // Both headers agree, but the checksum of an empty payload must be zero.
        view(data).putInt(LOCCRC, 1).putInt(directory(data) + CENCRC, 1);
        reject(data);
    }

    @Test
    void countsEveryEntryAndHonorsDuplicateSelectionWithoutOverwritingExistingFiles() throws IOException {
        byte[] bytes = zip("a", "one", "b", "middle", "c", "last");
        var data = view(bytes);
        int central = directory(bytes) + 2 * (CENHDR + 1);
        bytes[data.getInt(central + CENOFF) + LOCHDR] = 'a';
        bytes[central + CENHDR] = 'a';
        reject(bytes);
        var input = archive(bytes);
        var settings = ZipExtractor.builder().duplicatePolicy(ZipExtractor.DuplicatePolicy.KEEP_FIRST);
        var first = settings.build().extract(input, temp.resolve("first"));
        assertEquals(List.of("a", "b"), first.entries());
        assertEquals("one", Files.readString(temp.resolve("first/a")));
        assertEquals(DataSize.ofBytes(13), first.uncompressedSize());
        settings.duplicatePolicy(ZipExtractor.DuplicatePolicy.KEEP_LAST);
        var last = settings.build().extract(input, temp.resolve("last"));
        assertEquals("last", Files.readString(temp.resolve("last/a")));
        assertEquals(List.of("b", "a"), last.entries());
        var limited = settings.maxEntries(2).build();
        var error = assertThrows(SizeLimitExceededException.class, () -> limited.extract(input, temp.resolve("out")));
        assertEquals(2, error.entryLimit().orElseThrow());
        assertTrue(Files.notExists(temp.resolve("out")));
    }

    @Test
    void keepLastUsesTheLastSpellingOnCaseInsensitivePaths() throws IOException {
        assumeTrue(temp.resolve("a.txt").equals(temp.resolve("A.txt")));
        var input = archive(zip("a.txt", "one", "A.txt", "two"));
        var reader = ZipExtractor.builder().duplicatePolicy(ZipExtractor.DuplicatePolicy.KEEP_LAST).build();
        var existing = Files.createDirectory(temp.resolve("existing"));
        var fresh = temp.resolve("fresh");
        for (Path target : List.of(existing, fresh)) {
            assertEquals(List.of("A.txt"), reader.extract(input, target).entries());
            try (var files = Files.list(target)) {
                assertEquals(List.of("A.txt"), files.map(p -> p.getFileName().toString()).toList());
            }
            assertEquals("two", Files.readString(target.resolve("A.txt")));
        }
    }

    @Test
    void limitsDeclaredAndObservedSizesAndCompressionRatioEvenInDryRuns() throws IOException {
        var bytes = zip("a", "abc", "b", "defg");
        var path = archive(bytes);
        var target = temp.resolve("out");
        var perFile = ZipExtractor.builder().maxEntrySize(DataSize.ofBytes(3)).build();
        var aggregate = ZipExtractor.builder().maxTotalSize(DataSize.ofBytes(6)).build();
        var first = assertThrows(SizeLimitExceededException.class, () -> perFile.extract(path, target));
        assertEquals(DataSize.ofBytes(3), first.limit());
        assertTrue(first.entryLimit().isEmpty());
        assertEquals(DataSize.ofBytes(6),
            assertThrows(SizeLimitExceededException.class, () -> aggregate.extract(path, target)).limit());

        // A false directory size passes preflight, then fails on actual bytes.
        view(bytes).putInt(directory(bytes) + CENHDR + 1 + CENLEN, 3);
        archive(bytes);
        assertThrows(SizeLimitExceededException.class, () -> perFile.extract(path, target));
        assertThrows(SizeLimitExceededException.class, () -> aggregate.extract(path, target));
        reject(bytes);
        archive(zip("compressible", "a".repeat(50000)));
        var strict = ZipExtractor.builder().maxCompressionRatio(5).dryRun(true).build();
        assertThrows(SizeLimitExceededException.class, () -> strict.extract(path, target));
        assertTrue(Files.notExists(target));
    }

    @Test
    void detectsDirectoryAndLocalHeaderDisagreementTruncationAndDamagedPayload() throws IOException {
        reject(new byte[0]);
        reject(new byte[31]);
        byte[] clean = zip("a", "payload data");
        reject(Arrays.copyOf(clean, clean.length - 2));
        int central = directory(clean);
        int end = clean.length - ENDHDR;
        for (int pos : new int[] {LOCHDR, LOCHDR + 1, central, central + CENCRC, central + CENSIZ,
            central + CENHOW, central + CENFLG, central + CENDSK, central + CENCOM, end + 4, end + ENDSUB,
            end + ENDSIZ, end + ENDOFF, end + ENDCOM}) {
            byte[] copy = clean.clone();
            copy[pos] ^= 1;
            reject(copy);
        }
        byte[] mismatched = clean.clone();
        view(mismatched).putInt(central + CENLEN, 200);
        reject(mismatched);
        view(mismatched).putInt(central + CENLEN, -1);
        reject(mismatched);
        byte[] offset = clean.clone();
        view(offset).putInt(central + CENOFF, central);
        reject(offset);
        byte[] overlap = zip("a", "", "b", "");
        view(overlap).putInt(directory(overlap) + CENHDR + 1 + CENOFF, 0);
        reject(overlap);
        byte[] unlisted = Arrays.copyOf(clean, central + ENDHDR);
        view(unlisted).position(central).putInt((int) ENDSIG).put(new byte[12]).putInt(central).putShort((short) 0);
        reject(unlisted);
    }

    @Test
    void readsStoredFilesArchiveCommentsAndSingleDiskZip64Metadata() throws IOException {
        byte[] content = "stored".getBytes(UTF_8);
        var crc = new CRC32();
        crc.update(content);
        var output = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(output)) {
            zip.setComment("not a header");
            var entry = new ZipEntry("stored");
            entry.setMethod(STORED);
            entry.setSize(content.length);
            entry.setCrc(crc.getValue());
            entry.setExtra(new byte[] {7, 0, 1, 0, 5});
            zip.putNextEntry(entry);
            zip.write(content);
        }
        var stored = output.toByteArray();
        var result = reader.extract(archive(stored), temp.resolve("stored"));
        assertEquals(DataSize.ofBytes(content.length), result.uncompressedSize());
        assertArrayEquals(content, Files.readAllBytes(temp.resolve("stored/stored")));
        int header = view(stored).getInt(stored.length - 12 - ENDHDR + ENDOFF);
        int extra = header + CENHDR + 6;
        byte[] unix = stored.clone();
        view(unix).putShort(extra, (short) 0x756e);
        reject(unix);
        stored[extra + 2] = 7;
        reject(stored);

        byte[] small = zip("a", "b");
        int end = small.length - ENDHDR;
        int central = directory(small);
        var expanded = ByteBuffer.allocate(small.length + 76).order(LITTLE_ENDIAN);
        expanded.put(small, 0, end).putInt(0x06064b50).putLong(44).putInt(45).putLong(0)
            .putLong(1).putLong(1).putLong(end - central).putLong(central)
            .putInt(0x07064b50).putInt(0).putLong(end).putInt(1)
            .put(small, end, ENDHDR);
        var large = expanded.array();
        reader.extract(archive(large), temp.resolve("zip64"));
        assertEquals("b", Files.readString(temp.resolve("zip64/a")));
        for (long invalid : new long[] {-1, end + 1L, Long.MAX_VALUE}) {
            byte[] copy = large.clone();
            view(copy).putLong(end + 64, invalid);
            reject(copy);
        }
        for (int index : new int[] {0, 4, 16, 24, 60, 64, 72}) {
            byte[] copy = large.clone();
            copy[end + index] ^= 1;
            reject(copy);
        }
    }

    @Test
    void checksZip64PerEntryValuesAndRejectsConflictingMetadata() throws IOException {
        byte[] small = zip("a", "b");
        int central = directory(small);
        int packed = view(small).getInt(central + CENSIZ);
        byte[] sizes = ByteBuffer.allocate(28).order(LITTLE_ENDIAN).putShort((short) 1).putShort((short) 24)
            .putLong(1).putLong(packed).putLong(0).array();
        byte[] large = withExtra(small, sizes);
        var data = view(large);
        data.putInt(central + CENLEN, -1);
        data.putInt(central + CENSIZ, -1);
        data.putInt(central + CENOFF, -1);
        reader.extract(archive(large), temp.resolve("zip64-entry"));
        assertEquals("b", Files.readString(temp.resolve("zip64-entry/a")));

        data.putLong(central + CENHDR + 1 + 4, Long.MIN_VALUE);
        reject(large);
        reject(withExtra(small, new byte[]{1, 0, 0, 0, 1, 0, 0, 0}));
        reject(withExtra(small, new byte[]{1, 0}));
        var missing = withExtra(small, new byte[]{1, 0, 0, 0});
        view(missing).putInt(central + CENLEN, -1);
        reject(missing);
    }

    private static byte[] withExtra(byte[] original, byte[] extra) {
        int end = original.length - ENDHDR;
        int central = directory(original);
        var expanded = ByteBuffer.allocate(original.length + extra.length).order(LITTLE_ENDIAN);
        expanded.put(original, 0, end).put(extra).put(original, end, ENDHDR);
        expanded.putShort(central + CENEXT, (short) extra.length);
        expanded.putInt(end + extra.length + ENDSIZ, end - central + extra.length);
        return expanded.array();
    }

    @Test
    void rejectsLocalAndCentralTypeConflictsMalformedNamesAndImpossibleOffsets() throws IOException {
        byte[] bytes = zip("a", "payload");
        int central = directory(bytes);
        byte[] other = bytes.clone();
        view(other).putInt(central + CENATX, 0x400);
        reject(other);
        other = bytes.clone();
        view(other).putShort(central + CENHOW, (short) STORED);
        reject(other);
        other = bytes.clone();
        view(other).putInt(central + CENSIZ, central);
        reject(other);
        other = bytes.clone();
        other[0] = 0;
        reject(other);
        other = bytes.clone();
        other[LOCHDR] = (byte) 0xff;
        reject(other);
        other = bytes.clone();
        int end = other.length - ENDHDR;
        view(other).putShort(end + ENDTOT, (short) 2).putShort(end + ENDSUB, (short) 2);
        reject(other);
        other = bytes.clone();
        view(other).putShort(central + CENEXT, (short) 1000);
        reject(other);

        var accepting = ZipExtractor.builder().duplicatePolicy(ZipExtractor.DuplicatePolicy.KEEP_FIRST).build();
        var mixed = archive(zip("a/", "", "a", "collision"));
        assertThrows(IOException.class, () -> accepting.extract(mixed, temp.resolve("out")));
        assertThrows(IOException.class, () -> ZipPaths.resolve(temp, "x".repeat(4097)));
        assertThrows(IOException.class, () -> ZipPaths.resolve(temp, "字".repeat(1400)));
        assertEquals(temp.resolve("COMx"), ZipPaths.resolve(temp, "COMx"));
    }

    @Test
    void avoidsPublishingAfterTheLastProgressCallbackChangesAnExistingDestination() throws IOException {
        var input = archive(zip("first", "a", "last", "b"));
        var target = Files.createDirectory(temp.resolve("existing"));
        var reader = ZipExtractor.builder().onProgress(progress -> {
            if (progress.transferred().toBytes() == 2) Files.writeString(target.resolve("last"), "unrelated");
        }).build();
        assertThrows(IOException.class, () -> reader.extract(input, target));
        assertEquals("unrelated", Files.readString(target.resolve("last")));
        assertTrue(Files.notExists(target.resolve("first")));
    }
}
