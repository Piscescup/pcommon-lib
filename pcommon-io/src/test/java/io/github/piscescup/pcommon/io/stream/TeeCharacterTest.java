package io.github.piscescup.pcommon.io.stream;

import org.junit.jupiter.api.Test;

import java.io.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TeeCharacterTest {
    @Test
    void stillClosesTheHealthyBranchExactlyOnceWhenThePrimaryFails() throws IOException {
        var branch = new StringWriter() {
            int closes;

            @Override
            public void close() {
                closes++;
            }
        };
        var writer = new TeeWriter(failingWriter("primary"), branch);
        var failure = assertThrows(IOException.class, writer::close);
        assertEquals("primary", failure.getMessage());
        assertEquals(0, failure.getSuppressed().length);
        writer.close();
        assertEquals(1, branch.closes);
    }

    @Test
    void copiesOnlyReadCharactersAndDuplicatesRereads() throws IOException {
        var copy = new StringWriter();
        try (var reader = new TeeReader(new StringReader("abcd水"), copy)) {
            assertEquals('a', reader.read());
            assertEquals(1, reader.skip(1));
            reader.mark(5);
            assertEquals(2, reader.read(new char[5], 1, 2));
            reader.reset();
            assertEquals(3, reader.transferTo(Writer.nullWriter()));
            assertEquals(-1, reader.read());
        }
        assertEquals("acdcd水", copy.toString());
    }

    @Test
    void teesAllWriteFormsAndFlushesBothWriters() throws IOException {
        class Sink extends StringWriter {
            int flushes;

            @Override
            public void flush() {
                flushes++;
            }
        }
        var first = new Sink();
        var second = new Sink();
        try (var writer = new TeeWriter(first, second)) {
            writer.write('1');
            writer.write("01234", 2, 2);
            writer.write("a45b".toCharArray(), 1, 2);
            writer.append("水🌈");
            writer.flush();
            assertEquals(1, first.flushes);
            assertEquals(1, second.flushes);
        }
        assertEquals("12345水🌈", first.toString());
        assertEquals(first.toString(), second.toString());
    }

    @Test
    void attemptsBothFlushesAndDisallowsWritesAfterClose() throws IOException {
        var primary = new StringWriter() {
            @Override
            public void flush() {
                throw new IllegalStateException("first");
            }
        };
        var branch = new StringWriter() {
            @Override
            public void flush() {
                throw new IllegalStateException("second");
            }
        };
        var writer = new TeeWriter(primary, branch);
        var failure = assertThrows(IllegalStateException.class, writer::flush);
        assertEquals("first", failure.getMessage());
        assertEquals("second", failure.getSuppressed()[0].getMessage());
        writer.close();
        assertThrows(IOException.class, () -> writer.write("more"));
        assertThrows(IOException.class, writer::flush);
        var reader = new TeeReader(new StringReader("text"), new StringWriter());
        reader.close();
        assertThrows(IOException.class, reader::read);
    }

    @Test
    void keepsTheFirstCloseFailureAndSuppressesTheSecond() throws IOException {
        var writer = new TeeWriter(failingWriter("primary"), failingWriter("branch"));
        var failure = assertThrows(IOException.class, writer::close);
        assertEquals("primary", failure.getMessage());
        assertEquals("branch", failure.getSuppressed()[0].getMessage());
        writer.close();

        var reader = new TeeReader(new Reader() {
            @Override
            public int read(char[] buffer, int offset, int length) {
                return -1;
            }

            @Override
            public void close() throws IOException {
                throw new IOException("source");
            }
        }, failingWriter("copy"));
        var error = assertThrows(IOException.class, reader::close);
        assertEquals("source", error.getMessage());
        assertEquals("copy", error.getSuppressed()[0].getMessage());
        reader.close();
    }

    private Writer failingWriter(String message) {
        return new StringWriter() {
            @Override
            public void close() throws IOException {
                throw new IOException(message);
            }
        };
    }
}
