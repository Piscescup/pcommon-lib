package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ReplayableInputTest {
    @TempDir
    Path directory;

    @Test
    void usesMemoryUntilAnAdditionalByteAndSealsOnTheFirstRead() throws IOException {
        var output = new ThresholdOutputStream(DataSize.ofBytes(3), directory);
        output.write(1);
        output.write(new byte[]{2, 3});
        output.flush();
        assertFalse(output.spilled());
        assertTrue(FileUtils.isEmpty(directory));
        output.write(4);
        output.flush();
        assertTrue(output.spilled());
        assertFalse(FileUtils.isEmpty(directory));
        try (var input = output.openStream()) {
            assertArrayEquals(new byte[]{1, 2, 3, 4}, input.readAllBytes());
            assertThrows(IOException.class, () -> output.write(5));
            output.flush();
        }
        output.close();
        output.close();
        assertTrue(FileUtils.isEmpty(directory));
        assertThrows(IOException.class, output::openStream);
        assertThrows(IOException.class, output::flush);
        assertThrows(IOException.class, () -> output.write(5));
        assertThrows(IOException.class, () -> output.write(new byte[]{6, 7}));
        assertEquals(DataSize.ofBytes(4), output.size());
    }

    @Test
    void replaysIndependentlyFromBothStorageKindsAndLeavesTheSourceOpen() throws IOException {
        byte[] data = new byte[25_000];
        new Random(41).nextBytes(data);
        var builder = ReplayableInput.builder().tempDirectory(directory).maxSize(DataSize.ofBytes(data.length));
        for (long threshold : new long[]{0, 8_192, data.length}) {
            var input = new ByteArrayInputStream(data) {
                @Override
                public void close() {
                    fail("Input closed");
                }
            };
            var capture = builder.memoryThreshold(DataSize.ofBytes(threshold)).capture(input);
            assertEquals(DataSize.ofBytes(data.length), capture.size());
            assertEquals(threshold < data.length, capture.spilled());
            try (capture; var first = capture.openStream(); var second = capture.openStream()) {
                assertEquals(data[0] & 0xff, first.read());
                assertArrayEquals(data, second.readAllBytes());
                assertEquals(data.length - 1, first.readAllBytes().length);
            }
            assertThrows(IOException.class, capture::openStream);
            assertTrue(FileUtils.isEmpty(directory));
        }
    }

    @Test
    void removesSpillFilesOnOverflowAndSourceFailure() throws IOException {
        var builder = ReplayableInput.builder().tempDirectory(directory)
            .memoryThreshold(DataSize.ZERO).maxSize(DataSize.ofBytes(3));
        var input = new ByteArrayInputStream(new byte[5]);
        assertThrows(SizeLimitExceededException.class, () -> builder.capture(input));
        assertEquals(1, input.available());
        assertTrue(FileUtils.isEmpty(directory));
        var error = new IOException("Source error");
        var broken = new InputStream() {
            boolean started;

            @Override
            public int read() throws IOException {
                throw error;
            }

            @Override
            public int read(byte[] buffer, int offset, int length) throws IOException {
                if (started) throw error;
                started = true;
                buffer[offset] = 5;
                return 1;
            }
        };
        assertSame(error, assertThrows(IOException.class, () -> builder.capture(broken)));
        assertTrue(FileUtils.isEmpty(directory));
    }

    @Test
    void handlesEmptyCapturesAndSpillsInTheDefaultDirectory() throws IOException {
        var builder = ReplayableInput.builder().memoryThreshold(DataSize.ZERO);
        try (var data = builder.capture(InputStream.nullInputStream())) {
            assertFalse(data.spilled());
            assertEquals(DataSize.ZERO, data.size());
        }
        try (var data = builder.capture(new ByteArrayInputStream(new byte[]{5})); var input = data.openStream()) {
            assertTrue(data.spilled());
            assertEquals(5, input.read());
        }
    }

    @Test
    void retainsTheInMemoryPrefixIfSpillingFails() throws IOException {
        var missing = directory.resolve("missing");
        try (var output = new ThresholdOutputStream(DataSize.ofBytes(1), missing)) {
            output.write(1);
            assertThrows(IOException.class, () -> output.write(2));
            assertFalse(output.spilled());
            Files.createDirectory(missing);
            output.write(3);
            try (var input = output.openStream()) {
                assertArrayEquals(new byte[]{1, 3}, input.readAllBytes());
            }
        }
        assertTrue(FileUtils.isEmpty(missing));
    }
}
