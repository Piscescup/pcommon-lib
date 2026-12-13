package io.github.piscescup.pcommon.text.split;

import io.github.piscescup.pcommon.text.match.CharMatcher;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Immutable splitting rules. Empty pieces, including a trailing piece, are kept
 * by default. Trimming precedes omission and only emitted pieces count toward a limit.
 *
 * <pre>{@code
 * Splitter.on(',').trimResults().omitEmptyStrings().split("a, , b"); // [a, b]
 * Splitter.on('=').limit(2).split("key=a=b");                      // [key, a=b]
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Splitter {
    private record Boundary(int start, int end) {}

    @FunctionalInterface
    private interface Finder {
        Boundary next(int from);
    }

    private final Function<String, Finder> finderFactory;

    private final CharMatcher trimmer;

    private final boolean omitEmpty;

    private final int limit;

    private Splitter(Function<String, Finder> finderFactory) {
        this(finderFactory, null, false, Integer.MAX_VALUE);
    }

    private Splitter(Function<String, Finder> finderFactory, CharMatcher trimmer, boolean omitEmpty, int limit) {
        this.finderFactory = finderFactory;
        this.trimmer = trimmer;
        this.omitEmpty = omitEmpty;
        this.limit = limit;
    }

    /**
     * Splits on a literal character.
     *
     * @param separator the delimiter
     * @return the splitter
     */
    public static Splitter on(char separator) {
        return on(String.valueOf(separator));
    }

    /**
     * Splits on non-overlapping occurrences of a literal string.
     *
     * @param separator the nonempty delimiter
     * @return the splitter
     * @throws IllegalArgumentException if the separator is empty
     */
    public static Splitter on(String separator) {
        if (separator.isEmpty()) throw new IllegalArgumentException("Empty separator");
        return new Splitter(input -> from -> {
            int index = input.indexOf(separator, from);
            return index < 0 ? null : new Boundary(index, index + separator.length());
        });
    }

    /**
     * Splits on each matching Unicode code point.
     *
     * @param matcher the delimiter predicate
     * @return the splitter
     */
    public static Splitter on(CharMatcher matcher) {
        Objects.requireNonNull(matcher, "matcher");
        return new Splitter(input -> from -> {
            for (int i = from; i < input.length(); ) {
                int cp = input.codePointAt(i);
                int next = i + Character.charCount(cp);
                if (matcher.test(cp)) return new Boundary(i, next);
                i = next;
            }
            return null;
        });
    }

    /**
     * Compiles a delimiter pattern. All matches must consume input.
     *
     * @param regex the delimiter expression
     * @return the splitter
     * @see #on(Pattern)
     */
    public static Splitter onPattern(String regex) {
        return on(Pattern.compile(regex));
    }

    /**
     * Splits on regular expression matches. Each split operation owns a separate matcher.
     *
     * @param pattern the delimiter pattern
     * @return the splitter
     * @throws IllegalArgumentException if the pattern matches empty input or a
     *         zero-length delimiter is encountered while splitting
     */
    public static Splitter on(Pattern pattern) {
        if (pattern.matcher("").find()) throw new IllegalArgumentException("Pattern matches empty input");
        return new Splitter(input -> {
            Matcher matcher = pattern.matcher(input);
            return from -> {
                if (!matcher.find()) return null;
                if (matcher.start() == matcher.end()) {
                    throw new IllegalArgumentException("Zero-length separator at index " + matcher.start());
                }
                return new Boundary(matcher.start(), matcher.end());
            };
        });
    }

    /**
     * Makes fixed-size pieces, allowing a shorter final piece.
     *
     * @param length the number of Unicode code points per piece
     * @return the splitter
     * @throws IllegalArgumentException if length is not positive
     */
    public static Splitter fixedLength(int length) {
        if (length < 1) throw new IllegalArgumentException("Length must be positive");
        return new Splitter(input -> from -> {
            int end = from;
            for (int count = 0; count < length && end < input.length(); count++) {
                end += Character.charCount(input.codePointAt(end));
            }
            return end < input.length() ? new Boundary(end, end) : null;
        });
    }

    /** {@return a splitter that trims Java whitespace from each piece} */
    public Splitter trimResults() {
        return trimResults(CharMatcher.whitespace());
    }

    /**
     * Removes matching characters from the ends of each piece.
     *
     * @param matcher the trimming predicate
     * @return the configured splitter
     */
    public Splitter trimResults(CharMatcher matcher) {
        return new Splitter(finderFactory, Objects.requireNonNull(matcher, "matcher"), omitEmpty, limit);
    }

    /** {@return a splitter that discards pieces empty after trimming} */
    public Splitter omitEmptyStrings() {
        return new Splitter(finderFactory, trimmer, true, limit);
    }

    /**
     * Limits the number of results. The final piece includes the unsplit remainder.
     *
     * @param maxPieces the positive maximum number of results
     * @return the configured splitter
     * @throws IllegalArgumentException if the limit is not positive
     */
    public Splitter limit(int maxPieces) {
        if (maxPieces < 1) throw new IllegalArgumentException("Limit must be positive");
        return new Splitter(finderFactory, trimmer, omitEmpty, maxPieces);
    }

    /**
     * Splits the input in encounter order.
     *
     * @param input the text to split
     * @return an immutable list of pieces
     */
    public List<String> split(CharSequence input) {
        return splitToStream(input).toList();
    }

    /**
     * Splits the input into an array.
     *
     * @param input the text to split
     * @return the pieces in encounter order
     */
    public String[] splitToArray(CharSequence input) {
        return splitToStream(input).toArray(String[]::new);
    }

    /**
     * Reads pieces lazily from a snapshot of the input.
     *
     * @param input the text to split
     * @return a sequential stream of pieces
     */
    public Stream<String> splitToStream(CharSequence input) {
        String text = input.toString();
        Finder finder = finderFactory.apply(text);
        var pieces = new Spliterators.AbstractSpliterator<String>(Long.MAX_VALUE,
                Spliterator.ORDERED | Spliterator.NONNULL) {
            private int start;
            private int remaining = limit;

            @Override
            public boolean tryAdvance(Consumer<? super String> action) {
                Objects.requireNonNull(action, "action");
                while (start >= 0) {
                    int from = start;
                    Boundary boundary = remaining == 1 && !omitEmpty ? null : finder.next(from);
                    int end = boundary == null ? text.length() : boundary.start;
                    start = boundary == null ? -1 : boundary.end;
                    String piece = trim(text.substring(from, end));
                    if (omitEmpty && piece.isEmpty()) continue;

                    if (remaining == 1 && boundary != null) {
                        piece = trim(text.substring(from));
                        start = -1;
                    }
                    remaining--;
                    action.accept(piece);
                    return true;
                }
                return false;
            }
        };
        return StreamSupport.stream(pieces, false);
    }

    private String trim(String text) {
        return trimmer == null ? text : trimmer.trimFrom(text);
    }

    /**
     * Treats each piece as a key and value separated by a literal character.
     *
     * @param separator the key-value separator
     * @return the map splitter
     */
    public MapSplitter withKeyValueSeparator(char separator) {
        return withKeyValueSeparator(String.valueOf(separator));
    }

    /**
     * Treats each piece as a key and value separated by a literal string.
     *
     * @param separator the nonempty key-value separator
     * @return the map splitter
     */
    public MapSplitter withKeyValueSeparator(String separator) {
        if (separator.isEmpty()) throw new IllegalArgumentException("Empty key-value separator");
        return new MapSplitter(this, separator);
    }

    /**
     * Splits each entry at its first key-value separator and applies the outer
     * splitter's trimming rule to both sides. Empty values are retained.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     *                Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class MapSplitter {
        private final Splitter entries;
        private final String separator;

        private MapSplitter(Splitter entries, String separator) {
            this.entries = entries;
            this.separator = separator;
        }

        /**
         * Reads the entries in encounter order.
         *
         * @param input the text to split
         * @return an unmodifiable map in input order
         * @throws IllegalArgumentException for a missing separator, empty key or duplicate key
         */
        public Map<String, String> split(CharSequence input) {
            Map<String, String> result = new LinkedHashMap<>();
            entries.splitToStream(input).forEachOrdered(entry -> {
                int index = entry.indexOf(separator);
                if (index < 0) throw new IllegalArgumentException("Missing key-value separator");
                String key = entries.trim(entry.substring(0, index));
                if (key.isEmpty()) throw new IllegalArgumentException("Empty key");
                String value = entries.trim(entry.substring(index + separator.length()));
                if (result.putIfAbsent(key, value) != null) {
                    throw new IllegalArgumentException("Duplicate key " + key);
                }
            });
            return Collections.unmodifiableMap(result);
        }
    }
}
