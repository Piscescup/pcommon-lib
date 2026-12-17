package io.github.piscescup.pcommon.io.reader;

import io.github.piscescup.pcommon.io.exception.LineTooLongException;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Objects.requireNonNull;

/**
 * Reads numbered lines lazily. LF, CR and CRLF delimit lines and are excluded
 * from the content. An unterminated final line is included. A terminal separator
 * does not create an additional empty line. The reader owns the supplied source.
 *
 * <pre>{@code
 * try (var lines = LineReader.builder().skipBlankLines().maxLineLength(8192)
 *         .open(new StringReader("alpha\n\nbeta"))) {
 *     var numbers = lines.stream().map(Line::number).toList(); // [1, 3]
 * }
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class LineReader implements Closeable {
    private final BufferedReader reader;
    private final LineParser parser;
    private final boolean skipBlank;
    private boolean closed;

    private LineReader(Reader source, Builder builder) {
        reader = source instanceof BufferedReader buffered ? buffered : new BufferedReader(source);
        parser = new LineParser(builder.limit);
        skipBlank = builder.skipBlank;
    }

    /**
     * {@return a builder using UTF-8 as fallback and retaining blank lines}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Opens a file using the default settings.
     *
     * @param path the input file
     * @return the new reader
     * @throws IOException if opening fails
     */
    public static LineReader open(Path path) throws IOException {
        return builder().open(path);
    }

    /**
     * Reads the next selected line. An I/O failure closes this reader.
     *
     * @return the next line, empty at EOF
     * @throws LineTooLongException if the line exceeds the limit, including a skipped blank line
     * @throws IOException          if closed or reading fails
     */
    public Optional<Line> readLine() throws IOException {
        if (closed) throw new IOException("Line reader closed");
        try {
            while (true) {
                int ch = reader.read();
                Line line = ch < 0 ? parser.finish() : parser.accept((char) ch);
                if (line != null && (!skipBlank || !line.content().isBlank())) return Optional.of(line);
                if (ch < 0) return Optional.empty();
            }
        } catch (IOException failure) {
            try (this) {
                throw failure;
            }
        }
    }

    /**
     * Continues at the current position. Closing the stream closes this reader.
     * Use a single traversal at a time and close either the reader or the stream.
     *
     * @return an ordered stream that wraps I/O failures in {@link UncheckedIOException}
     */
    public Stream<Line> stream() {
        int characteristics = Spliterator.ORDERED | Spliterator.NONNULL;
        var lines = new Spliterators.AbstractSpliterator<Line>(Long.MAX_VALUE, characteristics) {
            @Override
            public boolean tryAdvance(Consumer<? super Line> action) {
                requireNonNull(action, "action");
                try {
                    var next = readLine();
                    next.ifPresent(action);
                    return next.isPresent();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }

            @Override
            public Spliterator<Line> trySplit() {
                return null;
            }
        };
        return StreamSupport.stream(lines, false).onClose(() -> {
            try {
                close();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    @Override
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        reader.close();
    }

    /**
     * Creates independent readers with the selected settings.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private Charset charset = UTF_8;
        private int limit = Integer.MAX_VALUE;
        private boolean skipBlank;

        private Builder() {
        }

        /**
         * Sets the fallback for byte sources. A detected BOM takes precedence.
         *
         * @param charset the fallback charset
         * @return this builder
         */
        public Builder charset(Charset charset) {
            this.charset = requireNonNull(charset, "charset");
            return this;
        }

        /**
         * Suppresses lines satisfying {@link String#isBlank()} while retaining
         * physical numbering.
         *
         * @return this builder
         */
        public Builder skipBlankLines() {
            skipBlank = true;
            return this;
        }

        /**
         * Checks the length as the line is assembled.
         *
         * @param length the maximum UTF-16 code units per line, excluding separators
         * @return this builder
         * @throws IllegalArgumentException if the limit is negative
         */
        public Builder maxLineLength(int length) {
            if (length < 0) throw new IllegalArgumentException("Negative line length");
            limit = length;
            return this;
        }

        /**
         * Opens a file with BOM detection.
         *
         * @param path the input file
         * @return the new reader
         * @throws IOException if opening or detecting the encoding fails
         */
        public LineReader open(Path path) throws IOException {
            return open(BomReader.open(path, charset));
        }

        /**
         * Takes ownership of a byte source and checks for a BOM.
         *
         * @param input the input stream
         * @return the new reader
         * @throws IOException if detecting the encoding fails
         */
        public LineReader open(InputStream input) throws IOException {
            return open(new BomReader(input, charset));
        }

        /**
         * Takes ownership of an already decoded source. Encoding settings
         * and BOM detection apply only to byte sources.
         *
         * @param reader the character source
         * @return the new reader
         */
        public LineReader open(Reader reader) {
            return new LineReader(requireNonNull(reader, "reader"), this);
        }
    }
}
