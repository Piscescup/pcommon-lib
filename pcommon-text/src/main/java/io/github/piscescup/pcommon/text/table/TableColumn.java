package io.github.piscescup.pcommon.text.table;

import java.util.function.Function;
import java.util.function.UnaryOperator;

import static java.util.Objects.requireNonNull;

/**
 * A reusable rule for extracting and displaying a column. Configuration
 * methods return copies. Extraction and formatting run during table assembly.
 * Only text and display settings survive in the resulting {@link TextTable}.
 *
 * <pre>{@code
 * record User(String name, int age) {}
 * var age = TableColumn.of("Age", User::age)
 *         .align(Alignment.RIGHT)
 *         .format(text -> text + " years");
 * }</pre>
 *
 * @param <T> the source row type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TableColumn<T> {
    private final String header;
    private final Function<? super T, ?> extractor;
    private final UnaryOperator<String> formatter;
    private final String nullText;
    private final Alignment alignment;
    private final int minWidth;
    private final int maxWidth;
    private final Overflow overflow;

    private TableColumn(String header, Function<? super T, ?> extractor,
                        UnaryOperator<String> formatter, String nullText, Alignment alignment,
                        int minWidth, int maxWidth, Overflow overflow) {
        this.header = requireNonNull(header, "header");
        this.extractor = requireNonNull(extractor, "extractor");
        this.formatter = requireNonNull(formatter, "formatter");
        this.nullText = requireNonNull(nullText, "nullText");
        this.alignment = alignment;
        if (minWidth < 1 || minWidth > maxWidth) {
            throw new IllegalArgumentException("Expected 1 <= minWidth <= maxWidth");
        }
        this.minWidth = minWidth;
        this.maxWidth = maxWidth;
        this.overflow = requireNonNull(overflow, "overflow");
    }

    /**
     * Defines a column for manually supplied cells.
     *
     * @param header the heading
     * @return a column that uses the cell itself as its value
     */
    public static TableColumn<Object> of(String header) {
        return of(header, Function.identity());
    }

    /**
     * Defines a column for an iterable source. To format a typed value,
     * compute the desired representation in the extractor.
     *
     * @param header    the heading
     * @param extractor reads or computes one value per source row
     * @param <T>       the source row type
     * @return a column with automatic alignment and no upper width limit
     */
    public static <T> TableColumn<T> of(String header, Function<? super T, ?> extractor) {
        return new TableColumn<>(header, extractor, UnaryOperator.identity(), "null",
            null, 1, Integer.MAX_VALUE, Overflow.ELLIPSIS);
    }

    /**
     * Overrides automatic alignment. By default a column whose non-null
     * values are all numbers aligns right. Other columns align left.
     *
     * @param alignment the alignment for the entire column
     * @return the configured column
     */
    public TableColumn<T> align(Alignment alignment) {
        return new TableColumn<>(header, extractor, formatter, nullText,
            requireNonNull(alignment, "alignment"), minWidth, maxWidth, overflow);
    }

    /**
     * Replaces the transformation applied to the text of each non-null value.
     * This retains the original value's numeric alignment hint.
     *
     * @param formatter transforms a value's string representation into non-null text
     * @return the configured column
     */
    public TableColumn<T> format(UnaryOperator<String> formatter) {
        return new TableColumn<>(header, extractor, formatter, nullText, alignment, minWidth, maxWidth, overflow);
    }

    /**
     * Chooses literal text for null values, bypassing the formatter.
     *
     * @param text the replacement, by default {@code "null"}
     * @return the configured column
     */
    public TableColumn<T> useForNull(String text) {
        return new TableColumn<>(header, extractor, formatter, text, alignment, minWidth, maxWidth, overflow);
    }

    /**
     * Sets the lower bound on the plain-text content width, excluding padding.
     *
     * @param width minimum display columns, by default one
     * @return the configured column
     * @throws IllegalArgumentException if outside the range from one to the maximum width
     */
    public TableColumn<T> minWidth(int width) {
        return new TableColumn<>(header, extractor, formatter, nullText, alignment, width, maxWidth, overflow);
    }

    /**
     * Sets the upper bound on the plain-text content width, excluding padding.
     *
     * @param width maximum display columns
     * @return the configured column
     * @throws IllegalArgumentException if below the minimum width
     */
    public TableColumn<T> maxWidth(int width) {
        return new TableColumn<>(header, extractor, formatter, nullText, alignment, minWidth, width, overflow);
    }

    /**
     * Chooses how to fit long lines in plain text.
     *
     * @param overflow the policy, by default {@link Overflow#ELLIPSIS}
     * @return the configured column
     */
    public TableColumn<T> overflow(Overflow overflow) {
        return new TableColumn<>(header, extractor, formatter, nullText, alignment, minWidth, maxWidth, overflow);
    }

    Object extract(T source) {
        return extractor.apply(source);
    }

    String display(Object value) {
        return value == null ? nullText : requireNonNull(formatter.apply(value.toString()), "formatted text");
    }

    TextTable.Column snapshot(Alignment inferred) {
        return new TextTable.Column(header, alignment == null ? inferred : alignment, minWidth, maxWidth, overflow);
    }
}
