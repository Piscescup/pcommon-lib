package io.github.piscescup.pcommon.io.transfer;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.IOUtils;
import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class CopyTest {
    @TempDir
    Path directory;

    @Test
    void reportsFileSizesAndCommitsOnlyAfterTheLastCallback() throws IOException {
        var source = Files.writeString(directory.resolve("source"), "hello");
        var target = Files.writeString(directory.resolve("target"), "old");
        var events = new ArrayList<CopyProgress>();
        var options = CopyOptions.builder().bufferSize(DataSize.ofBytes(2)).maxSize(DataSize.ofBytes(5))
            .onProgress(progress -> {
                assertEquals("old", Files.readString(target));
                events.add(progress);
            }).build();
        var result = FileUtils.copy(source, target, options);
        assertEquals("hello", Files.readString(target));
        assertEquals(DataSize.ofBytes(5), result.transferred());
        assertEquals(List.of(40.0, 80.0, 100.0),
            events.stream().map(p -> p.percentage().orElseThrow()).toList());
        assertEquals(Optional.of(Duration.ZERO), events.getLast().estimatedRemaining());
        assertTrue(result.bytesPerSecond() >= 0);
        assertTrue(result.elapsed().compareTo(events.getLast().elapsed()) >= 0);
    }

    @Test
    void cancelsBetweenWritesAndNeverReplacesTheOriginalOnFailure() throws IOException {
        var source = Files.writeString(directory.resolve("source"), "hello");
        var target = Files.writeString(directory.resolve("target"), "old");
        var cancelled = new AtomicBoolean();
        var builder = CopyOptions.builder().bufferSize(DataSize.ofBytes(2))
            .cancelWhen(cancelled::get).onProgress(_ -> cancelled.set(true));
        var options = builder.build();
        var failed = assertThrows(InterruptedIOException.class, () -> FileUtils.copy(source, target, options));
        assertEquals(2, failed.bytesTransferred);
        cancelled.set(false);
        var error = new IOException("listener");
        var failing = builder.onProgress(_ -> {
            throw error;
        }).build();
        assertSame(error, assertThrows(IOException.class, () -> FileUtils.copy(source, target, failing)));
        var limited = builder.onProgress(_ -> {
        }).maxSize(DataSize.ofBytes(3)).build();
        assertThrows(SizeLimitExceededException.class, () -> FileUtils.copy(source, target, limited));
        assertEquals("old", Files.readString(target));
        try (var children = Files.list(directory)) {
            assertEquals(2, children.count());
        }
        var output = new ByteArrayOutputStream();
        assertThrows(InterruptedIOException.class, () ->
            IOUtils.copy(new ByteArrayInputStream(new byte[4]), output, options));
        assertEquals(2, output.size());
    }

    @Test
    void distinguishesUnknownTotalsFromEmptyFiles() throws IOException {
        var events = new ArrayList<CopyProgress>();
        var options = CopyOptions.builder().onProgress(events::add).build();
        IOUtils.copy(InputStream.nullInputStream(), new ByteArrayOutputStream(), options);
        assertEquals(1, events.size());
        assertTrue(events.getFirst().percentage().isEmpty());
        assertTrue(events.getFirst().estimatedRemaining().isEmpty());
        Path empty = Files.createFile(directory.resolve("empty"));
        FileUtils.copy(empty, directory.resolve("nested/copy"), options);
        assertEquals(2, events.size());
        assertEquals(100, events.getLast().percentage().orElseThrow());
        assertEquals(DataSize.ZERO, events.getLast().transferred());
    }

    @Test
    void computesRateAndEtaAndValidatesOptions() {
        var total = Optional.of(DataSize.ofBytes(10));
        var progress = new CopyProgress(DataSize.ofBytes(4), total, Duration.ofMillis(500));
        assertEquals(8, progress.bytesPerSecond());
        assertEquals(Duration.ofMillis(750), progress.estimatedRemaining().orElseThrow());
        var initial = new CopyProgress(DataSize.ZERO, total, Duration.ZERO);
        assertTrue(initial.estimatedRemaining().isEmpty());
        assertEquals(0, initial.bytesPerSecond());
        assertThrows(IllegalArgumentException.class,
            () -> new CopyResult(DataSize.ZERO, Duration.ofSeconds(-1)));
        assertThrows(IllegalArgumentException.class,
            () -> new CopyProgress(DataSize.ZERO, total, Duration.ofSeconds(-1)));
        assertThrows(IllegalArgumentException.class, () -> CopyOptions.builder().bufferSize(DataSize.ZERO).build());
        assertThrows(IllegalArgumentException.class,
            () -> CopyOptions.builder().bufferSize(DataSize.ofGibibytes(3)).build());
    }

    @Test
    void failsIfAStreamCannotMakeProgress() {
        var stalled = new ByteArrayInputStream(new byte[5]) {
            @Override
            public int read(byte[] bytes, int offset, int length) {
                return 0;
            }
        };
        assertThrows(IOException.class,
            () -> IOUtils.copy(stalled, new ByteArrayOutputStream(), CopyOptions.builder().build()));
    }
}
