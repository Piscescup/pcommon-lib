package io.github.piscescup.pcommon.text.split;

import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.StringJoiner;

/**
 * Immutable rules for joining objects in encounter order. By default a null
 * element causes a {@link NullPointerException}. Choose either {@link #skipNulls()}
 * or {@link #useForNull(String)} to change this behavior.
 *
 * <pre>{@code
 * Joiner.on(", ").skipNulls().prefix("[").suffix("]").join(1, null, 3); // [1, 3]
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class Joiner {
    private final String separator;
    private final String prefix;
    private final String suffix;
    private final boolean skipNulls;
    private final String nullText;

    private Joiner(String separator, String prefix, String suffix, boolean skipNulls, String nullText) {
        this.separator = separator;
        this.prefix = prefix;
        this.suffix = suffix;
        this.skipNulls = skipNulls;
        this.nullText = nullText;
    }

    /**
     * Uses one character between elements.
     *
     * @param separator the delimiter
     * @return the joiner
     */
    public static Joiner on(char separator) {
        return on(String.valueOf(separator));
    }

    /**
     * Uses literal text between elements.
     *
     * @param separator the delimiter, possibly empty
     * @return the joiner
     */
    public static Joiner on(String separator) {
        return new Joiner(Objects.requireNonNull(separator, "separator"), "", "", false, null);
    }

    /**
     * Omits null elements or map entries containing a null key or value.
     *
     * @return the configured joiner
     * @throws IllegalStateException if a replacement for null was configured
     */
    public Joiner skipNulls() {
        if (nullText != null) throw new IllegalStateException("A null replacement is already configured");
        return new Joiner(separator, prefix, suffix, true, null);
    }

    /**
     * Substitutes literal text for null elements, keys and values.
     *
     * @param replacement the text to insert
     * @return the configured joiner
     * @throws IllegalStateException if null elements are configured to be skipped
     */
    public Joiner useForNull(String replacement) {
        if (skipNulls) throw new IllegalStateException("Null elements are configured to be skipped");
        return new Joiner(separator, prefix, suffix, false, Objects.requireNonNull(replacement, "replacement"));
    }

    /**
     * Sets the prefix, also used for empty input.
     *
     * @param text the opening text
     * @return the configured joiner
     */
    public Joiner prefix(String text) {
        return new Joiner(separator, Objects.requireNonNull(text, "prefix"), suffix, skipNulls, nullText);
    }

    /**
     * Sets the suffix, also used for empty input.
     *
     * @param text the closing text
     * @return the configured joiner
     */
    public Joiner suffix(String text) {
        return new Joiner(separator, prefix, Objects.requireNonNull(text, "suffix"), skipNulls, nullText);
    }

    /**
     * Joins the given elements.
     *
     * @param elements the elements to join
     * @return the joined text
     */
    public String join(Object... elements) {
        return join(Arrays.asList(elements));
    }

    /**
     * Joins the elements of an iterable.
     *
     * @param elements the elements to join
     * @return the joined text
     */
    public String join(Iterable<?> elements) {
        return join(elements.iterator());
    }

    /**
     * Consumes the remaining elements of the iterator.
     *
     * @param elements the elements to join
     * @return the joined text
     */
    public String join(Iterator<?> elements) {
        StringJoiner result = new StringJoiner(separator, prefix, suffix);
        while (elements.hasNext()) {
            Object element = elements.next();
            if (element == null && skipNulls) continue;
            result.add(render(element));
        }
        return result.toString();
    }

    private String render(Object value) {
        return value == null ? Objects.requireNonNull(nullText, "Null element") : value.toString();
    }

    /**
     * Creates a map joiner with a character between each key and value.
     *
     * @param separator the key-value delimiter
     * @return the configured map joiner
     */
    public MapJoiner withKeyValueSeparator(char separator) {
        return withKeyValueSeparator(String.valueOf(separator));
    }

    /**
     * Creates a map joiner with literal text between each key and value.
     *
     * @param separator the key-value delimiter
     * @return the configured map joiner
     */
    public MapJoiner withKeyValueSeparator(String separator) {
        return new MapJoiner(this, Objects.requireNonNull(separator, "separator"));
    }

    /**
     * Joins map entries in iteration order, using the enclosing joiner's null and
     * delimiter rules. Keys and values are written literally without encoding.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     *                Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class MapJoiner {
        private final Joiner entries;
        private final String separator;

        private MapJoiner(Joiner entries, String separator) {
            this.entries = entries;
            this.separator = separator;
        }

        /**
         * Joins the provided map.
         *
         * @param map the source entries
         * @return the joined text
         */
        public String join(Map<?, ?> map) {
            StringJoiner result = new StringJoiner(entries.separator, entries.prefix, entries.suffix);
            for (var entry : map.entrySet()) {
                Object key = entry.getKey();
                Object value = entry.getValue();
                if (entries.skipNulls && (key == null || value == null)) continue;
                result.add(entries.render(key) + separator + entries.render(value));
            }
            return result.toString();
        }
    }
}
