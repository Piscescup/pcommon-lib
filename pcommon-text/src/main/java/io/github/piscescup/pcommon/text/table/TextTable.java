package io.github.piscescup.pcommon.text.table;

import io.github.piscescup.pcommon.text.table.render.HtmlTableRenderer;
import io.github.piscescup.pcommon.text.table.render.MarkdownTableRenderer;
import io.github.piscescup.pcommon.text.table.render.PlainTextTableRenderer;
import io.github.piscescup.pcommon.text.table.render.TableRenderer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;

import static java.util.Objects.requireNonNull;

/**
 * Immutable, rectangular snapshot of a table with headers. Rendering uses
 * only the captured strings and column settings. It never revisits a data
 * source, retains its objects, or runs a formatter again.
 *
 * <pre>{@code
 * var manual = TextTable.builder()
 *         .headers("Name", "Age")
 *         .row("Alice", 20)
 *         .build();
 *
 * record User(String name, int age) {}
 * var table = TextTable.from(List.of(new User("Alice", 20)))
 *         .column("Name", User::name)
 *         .column("Age", User::age)
 *         .build();
 * String markdown = table.toMarkdown();
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TextTable {
    private static final TableRenderer PLAIN = PlainTextTableRenderer.builder().build();
    private static final TableRenderer MARKDOWN = new MarkdownTableRenderer();
    private static final TableRenderer HTML = new HtmlTableRenderer();

    private final List<Column> columns;
    private final List<List<String>> rows;

    private TextTable(List<Column> columns, List<List<String>> rows) {
        this.columns = List.copyOf(columns);
        this.rows = List.copyOf(rows);
    }

    /**
     * Resolved display settings for one column. Widths are measured in terminal
     * columns before padding and apply only to plain-text rendering.
     *
     * @param header    the heading
     * @param alignment horizontal alignment, including any inferred default
     * @param minWidth  minimum content width
     * @param maxWidth  maximum content width
     * @param overflow  how to fit lines within the column
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public record Column(String header, Alignment alignment, int minWidth, int maxWidth, Overflow overflow) {
        /**
         * Validates non-null metadata and a positive, ordered width range.
         */
        public Column {
            requireNonNull(header, "header");
            requireNonNull(alignment, "alignment");
            requireNonNull(overflow, "overflow");
            if (minWidth < 1 || minWidth > maxWidth) {
                throw new IllegalArgumentException("Expected 1 <= minWidth <= maxWidth");
            }
        }
    }

    /**
     * Starts a table with explicitly supplied rows.
     *
     * @return an empty row builder
     */
    public static RowBuilder builder() {
        return new RowBuilder();
    }

    /**
     * Starts a typed table. Each build traverses the source once, in encounter
     * order, so limit an unbounded source before passing it here.
     *
     * @param source the finite iterable
     * @param <T>    the element type
     * @return a builder that accepts column extractors
     */
    public static <T> Builder<T> from(Iterable<? extends T> source) {
        return new Builder<>(requireNonNull(source, "source"));
    }

    /**
     * Returns the ordered definitions without any callbacks.
     *
     * @return the immutable list of columns
     */
    public List<Column> columns() {
        return columns;
    }

    /**
     * Returns the full, formatted data cells before escaping or fitting to a width.
     *
     * @return an immutable list of immutable rows, excluding the header
     */
    public List<List<String>> rows() {
        return rows;
    }

    /**
     * Renders this snapshot using the supplied renderer.
     *
     * @param renderer a built-in or custom renderer
     * @return its output
     */
    public String render(TableRenderer renderer) {
        return requireNonNull(renderer, "renderer").render(this);
    }

    /**
     * Uses single-line borders and one space of padding on each side.
     *
     * @return the plain-text table
     */
    public String toPlainText() {
        return render(PLAIN);
    }

    /**
     * Renders using a specified plain-text border style.
     *
     * @param style the style to use
     * @return the plain-text table
     */
    public String toPlainText(TableStyle style) {
        return render(PlainTextTableRenderer.builder().style(style).build());
    }

    /**
     * Renders a Markdown pipe table.
     *
     * @return the Markdown table
     */
    public String toMarkdown() {
        return render(MARKDOWN);
    }

    /**
     * Renders a standalone HTML table element.
     *
     * @return the HTML fragment
     */
    public String toHtml() {
        return render(HTML);
    }

    /**
     * Collects headers and rows in insertion order. Each supplied array is
     * copied. Its values are formatted at build time.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class RowBuilder {
        private final List<TableColumn<Object>> columns = new ArrayList<>();
        private final List<Object[]> rows = new ArrayList<>();

        private RowBuilder() {
        }

        /**
         * Appends columns with default settings.
         *
         * @param headers the column headings
         * @return this builder
         * @throws IllegalStateException if a row has already been added
         */
        public RowBuilder headers(String... headers) {
            for (String header : List.of(headers)) column(TableColumn.of(header));
            return this;
        }

        /**
         * Adds a configured column. Its extractor receives the corresponding
         * cell of each row. Use {@link TableColumn#of(String)} for a direct value.
         *
         * @param column the column definition
         * @return this builder
         * @throws IllegalStateException if a row has already been added
         */
        public RowBuilder column(TableColumn<Object> column) {
            if (!rows.isEmpty()) throw new IllegalStateException("Define all columns before adding rows");
            columns.add(requireNonNull(column, "column"));
            return this;
        }

        /**
         * Appends one value per column. Individual values may be null.
         *
         * @param cells the row values. A null array denotes one null cell,
         *              as in {@code row((Object) null)}.
         * @return this builder
         * @throws IllegalStateException    if there are no columns
         * @throws IllegalArgumentException if the row length does not match the column count
         */
        public RowBuilder row(Object... cells) {
            if (columns.isEmpty()) throw new IllegalStateException("Define columns before adding rows");
            if (cells == null) cells = new Object[]{null};
            if (cells.length != columns.size()) {
                throw new IllegalArgumentException("Expected " + columns.size() + " cells, got " + cells.length);
            }
            rows.add(cells.clone());
            return this;
        }

        /**
         * Formats all rows and captures the table. Later additions do not affect the result.
         *
         * @return the table snapshot
         * @throws IllegalStateException if there are no columns
         */
        public TextTable build() {
            var data = new Assembly(columns);
            for (Object[] row : rows) data.add(i -> columns.get(i).extract(row[i]));
            return data.finish();
        }
    }

    /**
     * Collects column definitions without reading the source until {@link #build()}.
     *
     * @param <T> the source element type
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder<T> {
        private final Iterable<? extends T> source;
        private final List<TableColumn<? super T>> columns = new ArrayList<>();

        private Builder(Iterable<? extends T> source) {
            this.source = source;
        }

        /**
         * Appends a column with default settings.
         *
         * @param header    the heading
         * @param extractor reads or computes a value from an element
         * @return this builder
         */
        public Builder<T> column(String header, Function<? super T, ?> extractor) {
            return column(TableColumn.of(header, extractor));
        }

        /**
         * Appends one reusable column.
         *
         * @param column the column definition
         * @return this builder
         */
        public Builder<T> column(TableColumn<? super T> column) {
            columns.add(requireNonNull(column, "column"));
            return this;
        }

        /**
         * Appends reusable columns in order.
         *
         * @param definitions the column definitions
         * @return this builder
         */
        @SafeVarargs
        public final Builder<T> columns(TableColumn<? super T>... definitions) {
            for (var definition : definitions) requireNonNull(definition, "column");
            for (var definition : definitions) columns.add(definition);
            return this;
        }

        /**
         * Traverses the source once and invokes each extractor once per element.
         * A null element is passed through to the extractors.
         *
         * @return the table snapshot
         * @throws IllegalStateException if there are no columns
         */
        public TextTable build() {
            var data = new Assembly(columns);
            source.forEach(item -> data.add(i -> columns.get(i).extract(item)));
            return data.finish();
        }
    }

    // Collect numeric alignment hints while the raw values are still available.
    private static final class Assembly {
        private final List<? extends TableColumn<?>> definitions;
        private final Alignment[] inferred;
        private final List<List<String>> rows = new ArrayList<>();

        Assembly(List<? extends TableColumn<?>> definitions) {
            if (definitions.isEmpty()) throw new IllegalStateException("At least one column is required");
            this.definitions = definitions;
            this.inferred = new Alignment[definitions.size()];
        }

        void add(IntFunction<Object> valueAt) {
            var cells = new ArrayList<String>(definitions.size());
            for (int i = 0; i < inferred.length; i++) {
                Object value = valueAt.apply(i);
                if (value != null && inferred[i] != Alignment.LEFT) {
                    inferred[i] = value instanceof Number ? Alignment.RIGHT : Alignment.LEFT;
                }
                cells.add(definitions.get(i).display(value));
            }
            rows.add(List.copyOf(cells));
        }

        TextTable finish() {
            var columns = new ArrayList<Column>(definitions.size());
            for (int i = 0; i < inferred.length; i++) {
                columns.add(definitions.get(i).snapshot(inferred[i] == null ? Alignment.LEFT : inferred[i]));
            }
            return new TextTable(columns, rows);
        }
    }
}
