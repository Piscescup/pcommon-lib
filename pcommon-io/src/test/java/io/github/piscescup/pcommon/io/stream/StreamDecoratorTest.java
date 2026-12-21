package io.github.piscescup.pcommon.io.stream;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;
import io.github.piscescup.pcommon.io.size.DataSize;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class StreamDecoratorTest {
    private static final byte[] DATA = {1, 2, 3, 4, 5};

    @Test
    void countsReadsSkipsAndReplaysWithoutDoubleCountingBulkCalls() throws IOException {
        var input = new CountingInputStream(new ByteArrayInputStream(DATA));
        var sink = new ByteArrayOutputStream();
        var output = new CountingOutputStream(sink);
        assertEquals(1, input.read());
        input.mark(100);
        assertEquals(0, input.skip(-1));
        assertEquals(2, input.skip(2));
        input.reset();
        output.write(1);
        assertEquals(4, input.transferTo(output));
        assertEquals(-1, input.read());
        assertEquals(7, input.count());
        assertEquals(DataSize.ofBytes(7), input.size());
        assertEquals(5, output.count());
        assertEquals(DataSize.ofBytes(5), output.size());
        assertArrayEquals(DATA, sink.toByteArray());
        output.flush();
        output.close();
        input.close();
    }

    @Test
    void negativeSkipCannotRewindAFileOrReduceTheCount(@TempDir Path root) throws IOException {
        var path = Files.write(root.resolve("bytes"), DATA);
        try (var input = new CountingInputStream(new FileInputStream(path.toFile()))) {
            assertEquals(1, input.read());
            assertEquals(0, input.skip(-1));
            assertEquals(1, input.count());
            assertEquals(2, input.read());
            assertEquals(2, input.count());
        }
    }

    @Test
    void neverCountsFailedWrites() throws IOException {
        var sink = OutputStream.nullOutputStream();
        sink.close();
        var output = new CountingOutputStream(sink);
        assertThrows(IOException.class, () -> output.write(DATA));
        assertThrows(IOException.class, () -> output.write(1));
        assertEquals(0, output.count());
    }

    @Test
    void boundsAFrameWithoutConsumingTheNextByteAndRestoresItsMark() throws IOException {
        var source = new ByteArrayInputStream(DATA);
        var input = new BoundedInputStream(source, DataSize.ofBytes(4));
        assertEquals(4, input.available());
        assertEquals(1, input.read());
        input.mark(10);
        assertEquals(0, input.skip(-1));
        assertEquals(3, input.skip(10));
        assertEquals(0, input.skip(1));
        assertEquals(-1, input.read());
        assertEquals(0, input.read(new byte[0]));
        assertThrows(IndexOutOfBoundsException.class, () -> input.read(new byte[1], 2, 0));
        input.reset();
        assertEquals(DataSize.ofBytes(3), input.remaining());
        assertArrayEquals(new byte[]{2, 3, 4}, input.readAllBytes());
        assertEquals(DataSize.ZERO, input.remaining());
        assertEquals(5, source.read());
        var shortInput = new BoundedInputStream(source, DataSize.ofBytes(2));
        assertEquals(-1, shortInput.read());
        assertEquals(-1, shortInput.read(new byte[1]));
        assertEquals(DataSize.ofBytes(2), shortInput.remaining());
    }

    @Test
    void rejectsAnEntireOversizedWriteAndPreservesTheRemainingBudget() throws IOException {
        var sink = new ByteArrayOutputStream();
        var limit = DataSize.ofBytes(3);
        var output = new BoundedOutputStream(sink, limit);
        output.write(1);
        assertEquals(limit, assertThrows(SizeLimitExceededException.class, () -> output.write(DATA)).limit());
        assertEquals(DataSize.ofBytes(2), output.remaining());
        output.write(DATA, 1, 2);
        output.write(new byte[0]);
        assertThrows(SizeLimitExceededException.class, () -> output.write(4));
        assertThrows(IndexOutOfBoundsException.class, () -> output.write(DATA, 1, 6));
        assertArrayEquals(new byte[]{1, 2, 3}, sink.toByteArray());
    }

    @Test
    void teesOnlyReadBytesAndWritesTheSameBytesToBothOutputs() throws IOException {
        var first = new ByteArrayOutputStream();
        var second = new ByteArrayOutputStream();
        var branch = new TeeOutputStream(first, second);
        try (var input = new TeeInputStream(new ByteArrayInputStream(DATA), branch)) {
            assertEquals(1, input.read());
            input.skipNBytes(2);
            assertArrayEquals(new byte[]{4, 5}, input.readAllBytes());
            assertEquals(-1, input.read());
            branch.flush();
        }
        assertArrayEquals(new byte[]{1, 4, 5}, first.toByteArray());
        assertArrayEquals(first.toByteArray(), second.toByteArray());
    }

    @Test
    void triesBothClosesAndPreservesTheFirstFailure() {
        var primary = new IOException("primary");
        var secondary = new IOException("secondary");
        var input = new ByteArrayInputStream(DATA) {
            @Override
            public void close() throws IOException {
                throw primary;
            }
        };
        var output = new ByteArrayOutputStream() {
            @Override
            public void close() throws IOException {
                throw secondary;
            }
        };
        assertSame(primary, assertThrows(IOException.class, new TeeInputStream(input, output)::close));
        assertArrayEquals(new Throwable[]{secondary}, primary.getSuppressed());
        assertSame(secondary, assertThrows(IOException.class,
            new TeeOutputStream(OutputStream.nullOutputStream(), output)::close));
    }

    @Test
    void closingATeeTwiceDoesNotRepeatEitherCloseOrPermitFurtherTransfers() throws IOException {
        class Sink extends ByteArrayOutputStream {
            int closes;

            @Override
            public void close() {
                closes++;
            }
        }
        var primary = new Sink();
        var branch = new Sink();
        var output = new TeeOutputStream(primary, branch);
        output.close();
        output.close();
        assertEquals(1, primary.closes);
        assertEquals(1, branch.closes);
        assertThrows(IOException.class, () -> output.write(1));
        assertThrows(IOException.class, () -> output.write(DATA));
        assertThrows(IOException.class, output::flush);

        var copy = new Sink();
        var input = new TeeInputStream(new ByteArrayInputStream(DATA), copy);
        input.close();
        input.close();
        assertEquals(1, copy.closes);
        assertThrows(IOException.class, input::read);
        assertThrows(IOException.class, () -> input.read(new byte[1]));
    }

    @Test
    void flushAttemptsBothTeeDestinationsAndRetainsBothFailures() {
        var first = new IOException("primary");
        var second = new IOException("branch");
        var output = new TeeOutputStream(failingSink(first), failingSink(second));
        assertSame(first, assertThrows(IOException.class, output::flush));
        assertArrayEquals(new Throwable[]{second}, first.getSuppressed());
    }

    @Test
    void sharedTeeFailuresAreNeverSuppressedOntoThemselves() throws IOException {
        var shared = new IOException("shared");
        var output = new TeeOutputStream(failingSink(shared), failingSink(shared));
        assertSame(shared, assertThrows(IOException.class, output::flush));
        assertSame(shared, assertThrows(IOException.class, output::close));
        assertEquals(0, shared.getSuppressed().length);
        output.close();
    }

    private static OutputStream failingSink(IOException failure) {
        return new ByteArrayOutputStream() {
            @Override
            public void flush() throws IOException {
                throw failure;
            }

            @Override
            public void close() throws IOException {
                throw failure;
            }
        };
    }

    @Test
    void shieldsDetachWithoutClosingTheUnderlyingStreams() throws IOException {
        var input = new ByteArrayInputStream(DATA) {
            @Override
            public void close() {
                fail("Source closed");
            }
        };
        var output = new ByteArrayOutputStream() {
            int flushes;

            @Override
            public void close() {
                fail("Destination closed");
            }

            @Override
            public void flush() {
                flushes++;
            }
        };
        var reader = new CloseShieldInputStream(input);
        var writer = new CloseShieldOutputStream(output);
        writer.write(reader.read());
        writer.write(reader.readNBytes(2));
        writer.flush();
        assertEquals(1, output.flushes);
        reader.close();
        writer.close();
        writer.close();
        assertThrows(IOException.class, reader::read);
        assertThrows(IOException.class, () -> writer.write(0));
        assertThrows(IOException.class, writer::flush);
        assertEquals(2, output.flushes);
        input.transferTo(output);
        assertArrayEquals(DATA, output.toByteArray());
    }

    @Test
    void aFailedFinalFlushStillDetachesTheShield() throws IOException {
        var failure = new IOException("flush");
        var shield = new CloseShieldOutputStream(failingSink(failure));
        assertSame(failure, assertThrows(IOException.class, shield::close));
        shield.close();
        assertNotSame(failure, assertThrows(IOException.class, shield::flush));
        assertThrows(IOException.class, () -> shield.write(DATA));
    }

    @Test
    void peeksPastTheInitialBufferWithoutLosingOrExposingData() throws IOException {
        byte[] bytes = new byte[24_000];
        new Random(17).nextBytes(bytes);
        try (var input = new PeekableInputStream(new ByteArrayInputStream(bytes))) {
            assertEquals(bytes[0] & 0xff, input.peek());
            assertArrayEquals(new byte[0], input.peek(0));
            assertThrows(IllegalArgumentException.class, () -> input.peek(-1));
            input.peek(16_384)[0]++;
            assertArrayEquals(bytes, input.peek(30_000));
            assertEquals(bytes.length, input.available());
            assertEquals(bytes[0] & 0xff, input.read());
            input.skipNBytes(2);
            assertArrayEquals(java.util.Arrays.copyOfRange(bytes, 3, bytes.length), input.readAllBytes());
            assertEquals(-1, input.peek());
        }
    }

    @Test
    void generatesLargeInputsWithNoMaterializedBackingArray() throws IOException {
        long length = 3_000_000_000L;
        var input = new NullInputStream(DataSize.ofBytes(length));
        assertEquals(Integer.MAX_VALUE, input.available());
        assertEquals(0, input.skip(-1));
        assertEquals(length - 3, input.skip(length - 3));
        assertEquals(0, input.read());
        byte[] bytes = {1, 1, 1, 1};
        assertEquals(2, input.read(bytes, 1, 3));
        assertArrayEquals(new byte[]{1, 0, 0, 1}, bytes);
        assertEquals(0, input.read(new byte[0]));
        assertEquals(-1, input.read(bytes));
        assertEquals(-1, input.read());
        input.close();
        assertThrows(IOException.class, input::read);
        assertThrows(IOException.class, input::available);
    }
}
