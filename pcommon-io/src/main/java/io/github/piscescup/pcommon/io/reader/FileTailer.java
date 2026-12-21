package io.github.piscescup.pcommon.io.reader;

import io.github.piscescup.pcommon.function.failable.FailableConsumer;
import io.github.piscescup.pcommon.io.file.FileInfo;

import java.io.Closeable;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static java.nio.charset.CodingErrorAction.REPLACE;
import static java.nio.charset.CodingErrorAction.REPORT;
import static java.nio.charset.StandardCharsets.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.util.Objects.requireNonNull;

/**
 * Follows the current file at a path. Reads only complete lines, retaining
 * partial characters and an unterminated last line between polls. The file
 * may be absent between rotations. No file handle is kept between polls.
 * A missing file, detected replacement or truncation resets the pending
 * line, decoder and numbering. Only regular files are accepted.
 *
 * <p>Rotation detection compares file keys, length and a short sample before
 * the read position. An in-place rewrite preserving that sample can be missed.
 * One thread may poll or follow at a time. Another thread may call {@link #close()}
 * to stop following. A read or callback failure stops this tailer.
 *
 * <pre>{@code
 * Path log = directory.resolve("tail.log");
 * Files.writeString(log, "before\n");
 * try (var tailer = FileTailer.builder().startAtEnd().open(log)) {
 *     Files.writeString(log, "new\n", StandardOpenOption.APPEND);
 *     var lines = tailer.poll(); // [Line[number=1, content=new]]
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class FileTailer implements Closeable {
    private static final int SAMPLE_SIZE = 64;
    private static final Set<Charset> SAMPLE_CHARSETS = Set.of(US_ASCII, ISO_8859_1, UTF_8,
        UTF_16, UTF_16BE, UTF_16LE, UTF_32, UTF_32BE, UTF_32LE);

    private final Path path;
    private final CharsetDecoder decoder;
    private final int limit;
    private final long interval;
    private final ByteBuffer bytes = ByteBuffer.allocate(8192);
    private final CharBuffer chars = CharBuffer.allocate(8192);
    private final CountDownLatch stopped = new CountDownLatch(1);
    private final AtomicBoolean busy = new AtomicBoolean();

    private LineParser parser;
    private BasicFileAttributes previous;
    private long position;
    private byte[] sample;
    private boolean skipLeadingBom;

    private FileTailer(Path path, Builder builder) throws IOException {
        this.path = requireNonNull(path, "path");
        decoder = builder.charset.newDecoder();
        interval = builder.interval;
        limit = builder.limit;
        reset();
        if (builder.atEnd) {
            try (var file = openIfPresent()) {
                if (file != null) {
                    previous = file.attributes();
                    position = previous.size();
                    sample = sample(file.channel());
                    if (position > 0) resumeAtEnd(file.channel());
                }
            }
        }
    }

    /**
     * {@return a builder reading UTF-8 from the beginning at 250 ms intervals}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Starts at the beginning using the default settings.
     *
     * @param path the log path, which may not yet exist
     * @return a new tailer
     * @throws IOException if initialization fails
     */
    public static FileTailer open(Path path) throws IOException {
        return builder().open(path);
    }

    /**
     * Reads the complete lines available since the previous poll.
     *
     * @return an immutable list in file order, empty if no new line is complete
     * @throws IOException           if closed or reading fails
     * @throws IllegalStateException if already polling or following
     */
    public List<Line> poll() throws IOException {
        var lines = new ArrayList<Line>();
        poll(lines::add);
        return List.copyOf(lines);
    }

    /**
     * Streams new lines to a callback without collecting the entire batch.
     *
     * @param action the line consumer
     * @throws IOException           if closed, reading fails or the consumer fails
     * @throws IllegalStateException if already polling or following
     */
    public void poll(FailableConsumer<? super Line, ? extends IOException> action) throws IOException {
        requireNonNull(action, "action");
        enter();
        try {
            readAvailable(action);
        } finally {
            busy.set(false);
        }
    }

    /**
     * Polls on the calling thread until closed, interrupted or a callback fails.
     * Closing wakes a waiting follower immediately.
     *
     * @param action the line consumer
     * @throws IOException           if closed before starting, reading fails or the consumer fails
     * @throws InterruptedException  if interrupted while waiting for the next poll
     * @throws IllegalStateException if already polling or following
     */
    public void follow(FailableConsumer<? super Line, ? extends IOException> action)
        throws IOException, InterruptedException {
        requireNonNull(action, "action");
        enter();
        try {
            do {
                readAvailable(action);
            } while (!stopped.await(interval, TimeUnit.NANOSECONDS));
        } finally {
            busy.set(false);
        }
    }

    private void enter() throws IOException {
        if (stopped.getCount() == 0) throw new IOException("Tailer closed");
        if (!busy.compareAndSet(false, true)) throw new IllegalStateException("Tailer already in use");
    }

    private void reset() {
        previous = null;
        sample = new byte[0];
        position = 0;
        skipLeadingBom = !ByteOrderMark.decoderConsumesBom(decoder.charset());
        parser = new LineParser(limit);
        decoder.reset();
        bytes.clear();
    }

    private record OpenFile(SeekableByteChannel channel, BasicFileAttributes attributes) implements Closeable {
        @Override
        public void close() throws IOException {
            channel.close();
        }
    }

    private OpenFile openIfPresent() throws IOException {
        try {
            var attrs = Files.readAttributes(path, BasicFileAttributes.class, NOFOLLOW_LINKS);
            return new OpenFile(FileInfo.openRegularFile(path), attrs);
        } catch (NoSuchFileException missing) {
            return null;
        }
    }

    private void readAvailable(FailableConsumer<? super Line, ? extends IOException> action) throws IOException {
        try (var file = openIfPresent()) {
            if (file == null) {
                if (previous != null) reset();
                return;
            }
            var attrs = file.attributes();
            var channel = file.channel();
            if (previous != null && (attrs.size() < position
                || !Objects.equals(previous.fileKey(), attrs.fileKey())
                || !Arrays.equals(sample, sample(channel)))) {
                reset();
            }
            previous = attrs;
            channel.position(position);
            // Stop at the size observed for this poll even if writers keep appending.
            while (position < attrs.size() && stopped.getCount() != 0) {
                int n = readChunk(channel, attrs.size() - position);
                if (n < 0) {
                    reset();
                    return;
                }
                position += n;
                rememberSample(n);
                bytes.flip();
                decode(action);
                bytes.compact();
                // A writer may have truncated and regrown the file during delivery.
                // Never continue a pending line across a detected rewrite.
                if (position < attrs.size() && stopped.getCount() != 0 && !Arrays.equals(sample, sample(channel))) {
                    reset();
                    return;
                }
            }
        } catch (IOException | RuntimeException | Error failure) {
            close();
            throw failure;
        }
    }

    private int readChunk(SeekableByteChannel channel, long remaining) throws IOException {
        bytes.limit(bytes.position() + (int) Math.min(bytes.remaining(), remaining));
        int n = channel.read(bytes);
        if (n == 0) throw new IOException("Unable to make progress while decoding " + path);
        return n;
    }

    private void resumeAtEnd(SeekableByteChannel channel) throws IOException {
        skipLeadingBom = false;
        // Ignore malformed history, but decode every new byte strictly.
        decoder.onMalformedInput(REPLACE).onUnmappableCharacter(REPLACE);
        try {
            parser = new LineParser(limit, primeDecoder(channel));
        } finally {
            bytes.clear();
            decoder.onMalformedInput(REPORT).onUnmappableCharacter(REPORT);
        }
    }

    private boolean primeDecoder(SeekableByteChannel channel) throws IOException {
        var charset = decoder.charset();
        if (SAMPLE_CHARSETS.contains(charset)) {
            // Restore byte order even when the BOM is outside the sample.
            if (position > sample.length && (charset.equals(UTF_16) || charset.equals(UTF_32))) {
                decoder.decode(ByteBuffer.wrap(readAt(channel, 0, 4)), chars.clear(), false);
            }
            decoder.decode(ByteBuffer.wrap(sample), chars.clear(), false);
            return chars.position() > 0 && chars.get(chars.position() - 1) == '\r';
        }

        // A shift sequence (e.g. ISO-2022-JP) can precede the sample by any
        // distance. Replay only the initial bytes, without accumulating lines.
        channel.position(0);
        boolean afterCr = false;
        for (long remaining = position; remaining > 0;) {
            int n = readChunk(channel, remaining);
            if (n < 0) throw new IOException("File truncated while decoding history: " + path);
            remaining -= n;
            bytes.flip();
            CoderResult result;
            do {
                result = decodeBlock();
                if (result.isError()) result.throwException();
                if (chars.hasRemaining()) afterCr = chars.get(chars.limit() - 1) == '\r';
            } while (result.isOverflow());
            bytes.compact();
        }
        return afterCr;
    }

    // Capture bytes actually read, before the callback can change the underlying file.
    // A partial character retained by compact() was already sampled on its first read.
    private void rememberSample(int count) {
        int added = Math.min(count, SAMPLE_SIZE);
        int kept = Math.min(sample.length, SAMPLE_SIZE - added);
        byte[] next = kept + added == sample.length ? sample : new byte[kept + added];
        System.arraycopy(sample, sample.length - kept, next, 0, kept);
        bytes.get(bytes.position() - added, next, kept, added);
        sample = next;
    }

    private byte[] sample(SeekableByteChannel channel) throws IOException {
        int length = (int) Math.min(position, SAMPLE_SIZE);
        return readAt(channel, position - length, length);
    }

    private byte[] readAt(SeekableByteChannel channel, long offset, int length) throws IOException {
        var buffer = ByteBuffer.allocate(length);
        channel.position(offset);
        while (buffer.hasRemaining()) {
            int count = channel.read(buffer);
            if (count < 0) return new byte[0];
            if (count == 0) throw new IOException("Unable to read sample from " + path);
        }
        return buffer.array();
    }

    private CoderResult decodeBlock() throws IOException {
        chars.clear();
        int before = bytes.position();
        var result = decoder.decode(bytes, chars, false);
        chars.flip();
        if (result.isOverflow() && !chars.hasRemaining() && bytes.position() == before) {
            throw new IOException("Decoder made no progress");
        }
        return result;
    }

    private void decode(FailableConsumer<? super Line, ? extends IOException> action) throws IOException {
        while (true) {
            var result = decodeBlock();
            while (chars.hasRemaining() && stopped.getCount() != 0) {
                char value = chars.get();
                if (skipLeadingBom) {
                    skipLeadingBom = false;
                    if (value == '\uFEFF') continue;
                }
                Line line = parser.accept(value);
                if (line != null) action.acceptOrThrow(line);
            }
            if (stopped.getCount() == 0) return;
            if (result.isError()) result.throwException();
            if (result.isUnderflow()) return;
        }
    }

    /**
     * Requests termination and wakes a waiting follower. A callback already running may finish.
     */
    @Override
    public void close() {
        stopped.countDown();
    }

    /**
     * Configures independent tailers.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private Charset charset = UTF_8;
        private long interval = Duration.ofMillis(250).toNanos();
        private int limit = Integer.MAX_VALUE;
        private boolean atEnd;

        private Builder() {
        }

        /**
         * Selects the exact encoding. One initial byte order mark is skipped.
         *
         * @param charset the encoding of each log file
         * @return this builder
         */
        public Builder charset(Charset charset) {
            this.charset = requireNonNull(charset, "charset");
            return this;
        }

        /**
         * Ignores the current contents of an existing file. The initial end
         * must be a character boundary. An LF completing an existing CRLF
         * is skipped. New files are read from the beginning.
         *
         * <p>For {@link java.nio.charset.StandardCharsets} a short sample
         * and the byte order mark suffice. Other charsets may maintain
         * shift state, so opening reads the history once in bounded chunks.
         *
         * @return this builder
         */
        public Builder startAtEnd() {
            atEnd = true;
            return this;
        }

        /**
         * Sets a bound for an individual line, including a pending partial line.
         *
         * @param length the maximum UTF-16 code units excluding the terminator
         * @return this builder
         * @throws IllegalArgumentException if the limit is negative
         */
        public Builder maxLineLength(int length) {
            if (length < 0) throw new IllegalArgumentException("Negative line length");
            limit = length;
            return this;
        }

        /**
         * Sets the delay between {@link #follow} polls.
         *
         * @param interval the positive delay
         * @return this builder
         * @throws IllegalArgumentException for a nonpositive interval
         * @throws ArithmeticException      if the delay overflows a nanosecond count
         */
        public Builder pollInterval(Duration interval) {
            if (!interval.isPositive()) throw new IllegalArgumentException("Nonpositive poll interval");
            this.interval = interval.toNanos();
            return this;
        }

        /**
         * Creates a tailer without starting any threads.
         *
         * @param path the path to follow
         * @return a new tailer
         * @throws IOException if inspecting the initial file fails
         */
        public FileTailer open(Path path) throws IOException {
            return new FileTailer(path, this);
        }
    }
}
