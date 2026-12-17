package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.lang.reflect.ClassUtils;
import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.tree.TextTree;

import java.io.PrintStream;
import java.util.*;
import java.util.function.Function;

import static java.util.Objects.requireNonNull;

/**
 * An immutable, bounded snapshot of a value for inspection. Capture runs
 * synchronously in {@link #of(Object)} or {@link Builder#build()}. Printing
 * and rendering the snapshot never read the original values again.
 *
 * <pre>{@code
 * record User(String name, int age, @DumpIgnore String password) {}
 * var users = List.of(new User("Alice", 25, "private"), new User("Bob", 20, "private"));
 * Dump.print(users);
 * var preview = Dump.builder(users)
 *         .title("Users")
 *         .include("name", "age")
 *         .limit(10)
 *         .build();
 * String markdown = preview.toMarkdown();
 * String html = preview.toHtml();
 * }</pre>
 *
 * <p>Scalar values are displayed directly. Arrays, iterables and maps are
 * sampled in encounter order. Rows of the same object shape share a column
 * per property. Nested values have summaries in the table and details in
 * the tree. Identity references to ancestors stop expansion. Ordinary getter
 * and formatter failures become error markers. Errors and interrupted reads
 * propagate to the caller.
 *
 * <p>Optionals display their scalar contents directly or {@code <empty>}
 * when absent. Structured contents appear under {@code value} and follow
 * the same inspection limits and property exclusions as other nested values.
 *
 * <p>Inspection invokes public record accessors and conventional public
 * getters and reads public instance fields. This includes public members of
 * local or non-public types if their module permits reflective access.
 * Getters can have side effects. Use {@link DumpIgnore} or a property
 * filter to skip a getter before it runs.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see DumpName
 * @see io.github.piscescup.pcommon.lang.reflect.PropertyUtils
 * @since 1.0.0
 */
public final class Dump {
    private final DumpLayout layout;

    private Dump(DumpNode root, String title, boolean showTypes) {
        layout = new DumpLayout(root, title, showTypes);
    }

    /**
     * Captures a value with the default bounds of {@link #builder(Object)}.
     *
     * @param value the value to inspect, possibly null
     * @return the captured snapshot
     */
    public static Dump of(Object value) {
        return builder(value).build();
    }

    /**
     * Starts a capture with no property filters or title. Defaults are
     * 100 entries per container, two levels below the root, 10,000 nodes
     * and 256 graphemes per scalar. The builder retains the input until
     * discarded. Constructing the builder does not inspect it.
     *
     * @param value the input, possibly null
     * @return a new builder
     */
    public static Builder builder(Object value) {
        return new Builder(value);
    }

    /**
     * Captures a value and prints its plain-text form to standard output.
     *
     * @param value the input, possibly null
     */
    public static void print(Object value) {
        of(value).print();
    }

    /**
     * Prints this snapshot to the current standard output with a final line separator.
     */
    public void print() {
        printTo(System.out);
    }

    /**
     * Writes the plain-text snapshot and a line separator to an open stream.
     * The caller retains ownership of the stream.
     *
     * @param output the destination
     * @throws NullPointerException if the destination is null
     */
    public void printTo(PrintStream output) {
        requireNonNull(output, "output").println(toPlainText());
    }

    /**
     * Returns the summary table without the title, truncation notices or
     * expanded subtrees. A single object uses a row for each property.
     *
     * @return the flat table of captured values
     */
    public TextTable toTable() {
        return layout.toTable();
    }

    /**
     * Includes nested details, table blocks and truncation notices.
     *
     * @return the complete display tree
     */
    public TextTree toTree() {
        return layout.toTree();
    }

    /**
     * {@return the plain-text scalar, table or tree for this snapshot}
     */
    public String toPlainText() {
        return layout.toPlainText();
    }

    /**
     * {@return the snapshot as GitHub Flavored Markdown with native pipe tables}
     */
    public String toMarkdown() {
        return layout.toMarkdown();
    }

    /**
     * {@return an HTML fragment with escaped labels, values and table cells}
     */
    public String toHtml() {
        return layout.toHtml();
    }

    /**
     * Configures a capture. Each build starts a fresh inspection. Reuse
     * the resulting {@link Dump} when the source can only be traversed once.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private final Object value;
        private final Set<String> includes = new LinkedHashSet<>();
        private final Set<String> excludes = new LinkedHashSet<>();
        private final Map<Class<?>, Function<Object, String>> formats = new LinkedHashMap<>();
        private String title;
        private int limit = 100;
        private int maxDepth = 2;
        private int maxNodes = 10_000;
        private int maxStringLength = 256;
        private boolean showTypes;

        private Builder(Object value) {
            this.value = value;
        }

        /**
         * Sets the heading of the root display.
         *
         * @param title the literal heading
         * @return this builder
         * @throws NullPointerException     if the title is null
         * @throws IllegalArgumentException if the title is blank
         */
        public Builder title(String title) {
            this.title = nonBlank(title);
            return this;
        }

        /**
         * Selects properties of the root object or of rows in a root sequence.
         * Names are case-sensitive logical names before any {@link DumpName}
         * renaming. Repeated calls append names in order. Unknown names and
         * duplicates are ignored. An empty selection includes all properties.
         *
         * @param names the logical names
         * @return this builder
         * @throws NullPointerException     if the array or a name is null
         * @throws IllegalArgumentException if a name is blank
         */
        public Builder include(String... names) {
            includes.addAll(checkedNames(names));
            return this;
        }

        /**
         * Skips matching logical property names at every depth before reading
         * their values. Exclusions and {@link DumpIgnore} take precedence over
         * inclusions. Map entries are independent of property filters.
         *
         * @param names the logical names to exclude
         * @return this builder
         * @throws NullPointerException     if the array or a name is null
         * @throws IllegalArgumentException if a name is blank
         */
        public Builder exclude(String... names) {
            excludes.addAll(checkedNames(names));
            return this;
        }

        private static String nonBlank(String text) {
            if (requireNonNull(text, "text").isBlank()) throw new IllegalArgumentException("Expected nonblank text");
            return text;
        }

        private static List<String> checkedNames(String[] names) {
            var checked = List.of(names);
            checked.forEach(Builder::nonBlank);
            return checked;
        }

        /**
         * Limits the number of elements or entries taken from each container.
         * Unknown-length sequences are never advanced just to compute a total.
         * If the limit is reached their displayed count is a lower bound.
         *
         * @param maxRows maximum number to read, or zero to omit all rows
         * @return this builder
         * @throws IllegalArgumentException if negative
         */
        public Builder limit(int maxRows) {
            if (maxRows < 0) throw new IllegalArgumentException("Row limit must be non-negative");
            limit = maxRows;
            return this;
        }

        /**
         * Sets the expansion depth. The root and its rows are at depth zero.
         * A nested property or nested container adds one level. At the limit
         * scalar properties remain visible and deeper objects become summaries.
         *
         * @param depth levels to expand below the root, from 0 to 128
         * @return this builder
         * @throws IllegalArgumentException if outside this range
         */
        public Builder maxDepth(int depth) {
            if (depth < 0 || depth > 128) throw new IllegalArgumentException("Depth must be between 0 and 128");
            maxDepth = depth;
            return this;
        }

        /**
         * Bounds the total number of values inspected across the entire
         * snapshot, counting the root and counting map keys and values separately.
         *
         * @param count maximum number of values
         * @return this builder
         * @throws IllegalArgumentException if the count is not positive
         */
        public Builder maxNodes(int count) {
            if (count < 1) throw new IllegalArgumentException("Node limit must be positive");
            maxNodes = count;
            return this;
        }

        /**
         * Truncates scalar text at grapheme boundaries, including a final
         * ellipsis in the limit when characters are omitted.
         *
         * @param length maximum grapheme count
         * @return this builder
         * @throws IllegalArgumentException if the length is not positive
         */
        public Builder maxStringLength(int length) {
            if (length < 1) throw new IllegalArgumentException("String limit must be positive");
            maxStringLength = length;
            return this;
        }

        /**
         * Displays property types and the types of individual values.
         *
         * @return this builder
         */
        public Builder showTypes() {
            showTypes = true;
            return this;
        }

        /**
         * Formats matching non-null values as literal scalar text instead of
         * expanding their properties. An exact runtime type wins, followed
         * by the first matching supertype in registration order. Registering
         * the same type again replaces its formatter. Primitive tokens match
         * their wrappers. A null result is displayed as {@code null}.
         *
         * <pre>{@code
         * Dump.builder(items).format(LocalDate.class, date -> date.format(pattern)).build();
         * }</pre>
         *
         * @param type      the type to format
         * @param formatter the conversion applied during capture
         * @param <T>       the input type accepted by the formatter
         * @return this builder
         * @throws NullPointerException if either argument is null
         */
        public <T> Builder format(Class<T> type, Function<? super T, String> formatter) {
            Class<T> boxed = ClassUtils.boxed(requireNonNull(type, "type"));
            requireNonNull(formatter, "formatter");
            formats.put(boxed, input -> formatter.apply(boxed.cast(input)));
            return this;
        }

        /**
         * Inspects the input immediately and returns an independent snapshot.
         *
         * @return the captured dump
         */
        public Dump build() {
            var options = new DumpOptions(limit, maxDepth, maxNodes, maxStringLength,
                List.copyOf(includes), excludes, formats);
            String heading = title;
            boolean types = showTypes;
            return new Dump(new DumpSession(options).capture(value), heading, types);
        }
    }
}
