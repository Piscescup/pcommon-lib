package io.github.piscescup.pcommon.io.reader;

import java.io.Closeable;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.MalformedInputException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static java.nio.charset.StandardCharsets.*;
import static java.util.Objects.requireNonNull;

/**
 * Reads a seekable text file in reverse line order. Scans backward in blocks
 * and decodes each complete line forward, preserving multibyte characters.
 * Memory use is proportional to one block plus the longest line requested.
 * LF, CR and CRLF are supported. The file should remain unchanged while open.
 *
 * <p>A Unicode byte order mark overrides the fallback charset. Supported
 * encodings are UTF-8, UTF-16, UTF-32, US-ASCII and ISO-8859-1. Without a mark,
 * UTF-16 and UTF-32 default to big-endian.
 *
 * <pre>{@code
 * Path log = directory.resolve("reverse.log");
 * Files.writeString(log, "one\ntwo\nthree\n");
 * try (var reader = ReverseLineReader.open(log)) {
 *     var last = reader.readLines(2); // [three, two]
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ReverseLineReader implements Closeable {
    private static final int BLOCK_SIZE = 8192;

    private final SeekableByteChannel channel;
    private final ByteBuffer block = ByteBuffer.allocate(BLOCK_SIZE);
    private final CharsetDecoder decoder;
    private final int width;
    private final long start;
    private long blockStart = -1;
    private long end;
    private boolean first = true;
    private boolean finished;

    private ReverseLineReader(SeekableByteChannel channel, Charset fallback) throws IOException {
        this.channel = channel;
        end = channel.size();
        byte[] prefix = new byte[(int) Math.min(end, 4)];
        readFully(0, ByteBuffer.wrap(prefix));
        var mark = ByteOrderMark.detect(prefix);
        start = mark.map(ByteOrderMark::length).orElse(0);
        Charset charset = mark.map(ByteOrderMark::charset).orElse(fallback);
        if (charset.equals(UTF_16)) charset = UTF_16BE;
        if (charset.equals(UTF_32)) charset = UTF_32BE;
        if (charset.equals(UTF_8) || charset.equals(US_ASCII) || charset.equals(ISO_8859_1)) width = 1;
        else if (charset.equals(UTF_16LE) || charset.equals(UTF_16BE)) width = 2;
        else if (charset.equals(UTF_32LE) || charset.equals(UTF_32BE)) width = 4;
        else throw new IllegalArgumentException("Unsupported reverse encoding " + charset);
        if ((end - start) % width != 0) throw new MalformedInputException((int) ((end - start) % width));
        if (charset.equals(UTF_16LE) || charset.equals(UTF_32LE)) block.order(ByteOrder.LITTLE_ENDIAN);
        decoder = charset.newDecoder();
    }

    /**
     * Opens a file with UTF-8 as the fallback.
     *
     * @param path the file to read
     * @return a new reader positioned at the end
     * @throws IOException if opening or reading the prefix fails
     */
    public static ReverseLineReader open(Path path) throws IOException {
        return open(path, UTF_8);
    }

    /**
     * Opens a file with a specified fallback.
     *
     * @param path     the file to read
     * @param fallback the encoding for an unmarked file
     * @return a new reader positioned at the end
     * @throws IllegalArgumentException if the effective charset is unsupported
     * @throws IOException              if opening fails or a fixed-width code unit is incomplete
     */
    public static ReverseLineReader open(Path path, Charset fallback) throws IOException {
        requireNonNull(fallback, "fallback");
        var channel = Files.newByteChannel(path);
        try {
            return new ReverseLineReader(channel, fallback);
        } catch (IOException | RuntimeException | Error failure) {
            try (channel) {
                throw failure;
            }
        }
    }

    /**
     * {@return the effective charset}
     */
    public Charset charset() {
        return decoder.charset();
    }

    /**
     * Reads the previous line, excluding its terminator. A trailing separator
     * does not add an empty line.
     *
     * @return the next line in reverse order, empty at the start of the file
     * @throws IOException if closed, malformed, truncated or too large for a single line buffer
     */
    public Optional<String> readLine() throws IOException {
        if (!channel.isOpen()) throw new IOException("Reader closed");
        while (!finished) {
            long to = end;
            long from = to;
            while (from > start) {
                int unit = unitAt(from - width);
                if (unit == '\r' || unit == '\n') break;
                from -= width;
            }
            boolean atStart = from == start;
            long nextEnd = from;
            if (!atStart) {
                nextEnd -= width;
                if (unitAt(nextEnd) == '\n' && nextEnd > start && unitAt(nextEnd - width) == '\r') {
                    nextEnd -= width;
                }
            }
            // A failed separator lookup or line read must leave the cursor on this line.
            String line = decode(from, to);
            boolean trailing = first && from == to;
            end = nextEnd;
            finished = atStart;
            first = false;
            if (!trailing) return Optional.of(line);
        }
        return Optional.empty();
    }

    /**
     * Collects at most the next requested number of lines, newest first.
     *
     * @param count the maximum number of lines
     * @return an unmodifiable list, possibly empty
     * @throws IllegalArgumentException if the requested count is negative
     * @throws IOException              if reading or decoding fails
     */
    public List<String> readLines(int count) throws IOException {
        if (count < 0) throw new IllegalArgumentException("Negative line count");
        var lines = new ArrayList<String>();
        while (lines.size() < count) {
            var line = readLine();
            if (line.isEmpty()) break;
            lines.add(line.orElseThrow());
        }
        return List.copyOf(lines);
    }

    private int unitAt(long position) throws IOException {
        if (blockStart < 0 || position < blockStart || position >= blockStart + block.limit()) {
            long base = Math.max(start, position + width - BLOCK_SIZE);
            // A partial refill can overwrite bytes from the previous block.
            blockStart = -1;
            block.clear().limit((int) (position + width - base));
            readFully(base, block);
            block.flip();
            blockStart = base;
        }
        int index = (int) (position - blockStart);
        return switch (width) {
            case 1 -> block.get(index) & 0xff;
            case 2 -> block.getChar(index);
            default -> block.getInt(index);
        };
    }

    private String decode(long from, long to) throws IOException {
        if (from == to) return "";
        if (to - from > Integer.MAX_VALUE - 8) throw new IOException("Line is too large");
        int length = (int) (to - from);
        ByteBuffer bytes;
        if (from >= blockStart && to <= blockStart + block.limit()) {
            bytes = block.slice((int) (from - blockStart), length);
        } else {
            // Only lines crossing a block boundary need another file read.
            bytes = ByteBuffer.allocate(length);
            readFully(from, bytes);
            bytes.flip();
        }
        // Each line starts a fresh decoding operation. Its leading U+FEFF
        // is content because the file-level signature was already excluded.
        boolean leadingMark = width == 4 && bytes.order(block.order()).getInt(0) == '\uFEFF';
        String text = decoder.decode(bytes).toString();
        return leadingMark ? "\uFEFF" + text : text;
    }

    private void readFully(long offset, ByteBuffer buffer) throws IOException {
        channel.position(offset);
        while (buffer.hasRemaining()) {
            int count = channel.read(buffer);
            if (count < 0) throw new EOFException("File truncated while reading backwards");
            if (count == 0) throw new IOException("Unable to make progress while reading backwards");
        }
    }

    @Override
    public void close() throws IOException {
        channel.close();
    }
}
