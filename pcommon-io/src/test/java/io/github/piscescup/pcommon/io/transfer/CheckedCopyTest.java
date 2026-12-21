package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.IOUtils;
import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.file.FileChecksums;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Random;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class CheckedCopyTest {
    private static final String SHA256 = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

    @TempDir
    Path directory;

    @Test
    void computesKnownDigestsAndCrc32() throws IOException {
        var file = Files.writeString(directory.resolve("source"), "abc");
        assertEquals(SHA256, FileChecksums.sha256(file));
        assertEquals("ddaf35a193617abacc417349ae20413112e6fa4e89a97ea20a9eeee64b55d39a"
            + "2192992a274fc1a836ba3c23a3feebbd454d4423643ce80e2a9ac94fa54ca49f", FileChecksums.sha512(file));
        assertEquals(0x352441c2L, FileChecksums.crc32(file));
        assertThrows(IOException.class, () -> FileChecksums.sha256(directory));
        assertThrows(IllegalArgumentException.class, () -> FileChecksums.digest(file, "not-an-algorithm"));
    }

    @Test
    void verificationPrecedesReplacementEvenForAnEmptyTransfer() throws IOException {
        var file = Files.writeString(directory.resolve("source"), "abc");
        var target = Files.writeString(directory.resolve("target"), "old");
        var builder = CopyOptions.builder().bufferSize(DataSize.ofBytes(1)).verifySha256(SHA256.toUpperCase());
        var verified = builder.build();
        var unchecked = builder.digest("SHA-512").build();
        assertEquals(Optional.of(SHA256), verified.expectedDigest());
        assertTrue(unchecked.expectedDigest().isEmpty());
        assertEquals(Optional.of(SHA256), FileUtils.copy(file, target, verified).digest());
        assertEquals(Optional.of(SHA256), FileUtils.copy(file, target, verified).digest());
        Files.writeString(file, "");
        assertThrows(IOException.class, () -> FileUtils.copy(file, target, verified));
        assertEquals("abc", Files.readString(target));
        try (var entries = Files.list(directory)) {
            assertEquals(2, entries.count());
        }
        assertEquals(Optional.of(FileChecksums.sha512(file)), FileUtils.copy(file, target, unchecked).digest());
        assertThrows(IllegalArgumentException.class, () -> builder.verifySha256("").build());
        assertThrows(IllegalArgumentException.class, () -> builder.verifySha256("00").build());
        assertThrows(IllegalArgumentException.class, () -> builder.verifySha256("gg".repeat(32)).build());
    }

    @Test
    void retainsTheOriginalConstructorsAndValidatesDigestSettingsBeforeCopying() throws IOException {
        var size = DataSize.ofBytes(3);
        var options = new CopyOptions(size, size, _ -> {
        }, () -> false);
        var input = new ByteArrayInputStream("abc".getBytes(UTF_8));
        var result = IOUtils.copy(input, new ByteArrayOutputStream(), options);
        assertTrue(result.digest().isEmpty());
        assertTrue(options.newDigest().isEmpty());
        assertEquals(3, new CopyResult(size, Duration.ofSeconds(1)).bytesPerSecond());
        assertThrows(IllegalArgumentException.class, () -> CopyOptions.builder().digest("missing-digest").build());
        assertThrows(IllegalArgumentException.class, () -> new CopyOptions(size, size, _ -> {
        }, () -> false,
            Optional.empty(), Optional.of(SHA256)));
    }

    @Test
    void streamVerificationRetainsBytesAlreadyWritten() {
        var target = new ByteArrayOutputStream();
        var options = CopyOptions.builder().verifySha256(SHA256).build();
        var source = new ByteArrayInputStream("ab".getBytes(UTF_8));
        assertThrows(IOException.class, () -> IOUtils.copy(source, target, options));
        assertEquals("ab", target.toString(UTF_8));
    }

    @Test
    void anOffsetAtOrBeyondTheInitialEndDoesNotCopyConcurrentAppends() throws IOException {
        for (int offset : new int[]{3, 10}) {
            var source = Files.writeString(directory.resolve("growing"), "abc");
            var target = Files.writeString(directory.resolve("target"), "previous");
            var progress = new ArrayList<CopyProgress>();
            var options = CopyOptions.builder().onProgress(progress::add).cancelWhen(() -> {
                try {
                    Files.writeString(source, "def", java.nio.file.StandardOpenOption.APPEND);
                } catch (IOException failure) {
                    throw new UncheckedIOException(failure);
                }
                return false;
            }).build();
            var result = FileUtils.copyRange(source, target, DataSize.ofBytes(offset), DataSize.ofBytes(2), options);
            assertEquals(DataSize.ZERO, result.transferred());
            assertEquals("", Files.readString(target));
            assertEquals(1, progress.size());
            assertEquals(Optional.of(DataSize.ZERO), progress.getFirst().total());
        }
    }

    @Test
    void rangeDoesNotProbeTheFollowingByteOrRequireAFullWindow() throws IOException {
        var source = new ByteArrayInputStream("1abc2".getBytes(UTF_8));
        var target = new ByteArrayOutputStream();
        assertEquals(3, IOUtils.copyRange(source, target, DataSize.ofBytes(1), DataSize.ofBytes(3)));
        assertEquals("abc", target.toString(UTF_8));
        assertEquals('2', source.read());
        assertEquals(0, IOUtils.copyRange(source, target, DataSize.ofBytes(1), DataSize.ofBytes(3)));
        assertEquals(0, IOUtils.copyRange(source, target, DataSize.ZERO, DataSize.ZERO));
    }

    @Test
    void distinguishesTruncatedGzipFromAnOffsetPastTheEnd() throws IOException {
        var data = new byte[8192];
        new Random(41).nextBytes(data);
        var packed = new ByteArrayOutputStream();
        try (var gzip = new GZIPOutputStream(packed)) {
            gzip.write(data);
        }
        var target = new ByteArrayOutputStream();
        var bytes = packed.toByteArray();
        var length = DataSize.ofBytes(16);
        try (var input = new GZIPInputStream(new ByteArrayInputStream(bytes, 0, bytes.length / 2))) {
            assertThrows(EOFException.class, () -> IOUtils.copyRange(input, target, DataSize.ofBytes(6000), length));
        }
        try (var input = new GZIPInputStream(new ByteArrayInputStream(bytes))) {
            assertEquals(0, IOUtils.copyRange(input, target, DataSize.ofBytes(9000), length));
        }
        assertEquals(0, target.size());
    }

    @Test
    void fallsBackToReadingWhenSkipStallsAndRejectsInvalidSkipCounts() throws IOException {
        var input = new ByteArrayInputStream("12abc4".getBytes(UTF_8)) {
            @Override
            public long skip(long n) {
                return 0;
            }
        };
        var output = new ByteArrayOutputStream();
        assertEquals(3, IOUtils.copyRange(input, output, DataSize.ofBytes(2), DataSize.ofBytes(3)));
        assertEquals("abc", output.toString(UTF_8));
        assertEquals('4', input.read());

        for (long invalid : new long[]{-1, 2}) {
            var broken = new ByteArrayInputStream(new byte[0]) {
                @Override
                public long skip(long n) {
                    return invalid;
                }
            };
            assertThrows(IOException.class, () -> IOUtils.copyRange(broken, output, DataSize.ofBytes(1), DataSize.ZERO));
        }
    }

    @Test
    void propagatesTheOriginalFailureFromBothWaysOfSkipping() {
        var failure = new EOFException("truncated");
        for (boolean failOnSkip : new boolean[]{true, false}) {
            var source = new InputStream() {
                @Override
                public long skip(long n) throws IOException {
                    if (failOnSkip) throw failure;
                    return 0;
                }

                @Override
                public int read() throws IOException {
                    throw failure;
                }
            };
            var target = new ByteArrayOutputStream();
            assertSame(failure, assertThrows(EOFException.class,
                () -> IOUtils.copyRange(source, target, DataSize.ofBytes(1), DataSize.ofBytes(1))));
            assertEquals(0, target.size());
        }
    }

    @Test
    void appliesLimitProgressAndDigestToTheRangeOnly() throws IOException {
        var file = Files.writeString(directory.resolve("source"), "1abc2");
        var target = directory.resolve("copy");
        var events = new ArrayList<CopyProgress>();
        var options = CopyOptions.builder().verifySha256(SHA256).onProgress(events::add)
            .maxSize(DataSize.ofBytes(3)).build();
        var one = DataSize.ofBytes(1);
        var three = DataSize.ofBytes(3);
        var result = FileUtils.copyRange(file, target, one, three, options);
        assertEquals(three, result.transferred());
        assertEquals(Optional.of(three), events.getLast().total());
        assertEquals(Optional.of(SHA256), result.digest());
        assertThrows(SizeLimitExceededException.class,
            () -> FileUtils.copyRange(file, target, one, DataSize.ofBytes(4), options));
        assertEquals("abc", Files.readString(target));
        var huge = DataSize.ofBytes(Long.MAX_VALUE);
        assertEquals(one, FileUtils.copyRange(file, target, DataSize.ofBytes(4), huge).transferred());
        assertEquals("2", Files.readString(target));
        assertEquals(DataSize.ZERO, FileUtils.copyRange(file, target, huge, huge).transferred());
        assertEquals(0, Files.size(target));
    }
}
