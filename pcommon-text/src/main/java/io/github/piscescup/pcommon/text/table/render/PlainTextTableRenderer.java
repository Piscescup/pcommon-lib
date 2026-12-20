package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.table.Overflow;
import io.github.piscescup.pcommon.text.table.TableStyle;
import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.table.TextTable.Column;
import io.github.piscescup.pcommon.text.unicode.TextWidth;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static java.util.Objects.requireNonNull;

/**
 * Lays out an immutable table in terminal display columns. Each physical
 * line honors the content width, alignment and padding of its column.
 * Explicit breaks, including trailing empty lines, are preserved. Tabs
 * become four spaces and other non-line-break controls are replaced by
 * U+FFFD. A wide grapheme that cannot fit even on an empty wrapped line
 * is represented by an ellipsis.
 *
 * <pre>{@code
 * var renderer = PlainTextTableRenderer.builder()
 *         .style(TableStyle.ROUNDED)
 *         .padding(1)
 *         .maxWidth(120)
 *         .build();
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see TextWidth
 * @since 1.0.0
 */
public final class PlainTextTableRenderer implements TableRenderer {
    private static final Pattern BREAK = Pattern.compile("\\R");
    private static final Pattern CONTROLS = Pattern.compile("[\\p{Cc}&&[^\\t-\\r\\x85]]");

    private final TableStyle style;
    private final Border border;
    private final int padding;
    private final int maxWidth;

    private PlainTextTableRenderer(Builder builder) {
        this.style = builder.style;
        this.padding = builder.padding;
        this.maxWidth = builder.maxWidth;
        this.border = switch (style) {
            case ASCII -> new Border("+++", "+++", "+++", '-', '|');
            case SINGLE -> new Border("┌┬┐", "├┼┤", "└┴┘", '─', '│');
            case DOUBLE -> new Border("╔╦╗", "╠╬╣", "╚╩╝", '═', '║');
            case ROUNDED -> new Border("╭┬╮", "├┼┤", "╰┴╯", '─', '│');
            case MINIMAL, BORDERLESS -> new Border("", " ", "", '─', ' ');
        };
    }

    /**
     * Starts with single-line borders, one space of padding and no width cap.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Renders the table using LF line separators, without a final line break.
     *
     * @param table the table to render
     * @return the laid-out table
     * @throws IllegalArgumentException if the width limit cannot accommodate
     *                                  the minimum column widths, padding and borders
     */
    @Override
    public String render(TextTable table) {
        List<Column> columns = table.columns();
        List<String> headers = columns.stream().map(Column::header).toList();
        int[] widths = widths(columns, headers, table.rows());
        var out = new StringBuilder();
        if (border.boxed()) rule(out, widths, border.top);
        row(out, columns, widths, headers);
        if (style == TableStyle.MINIMAL || (border.boxed() && !table.rows().isEmpty())) {
            rule(out, widths, border.middle);
        }
        for (var cells : table.rows()) row(out, columns, widths, cells);
        if (border.boxed()) rule(out, widths, border.bottom);
        out.setLength(out.length() - 1);
        return out.toString();
    }

    private int[] widths(List<Column> columns, List<String> headers, List<List<String>> rows) {
        int count = columns.size();
        long separators = border.boxed() ? count + 1L : count - 1L;
        long budget = maxWidth - separators - 2L * padding * count;
        int[] widths = new int[count];
        long total = 0;
        for (int i = 0; i < count; i++) {
            var column = columns.get(i);
            widths[i] = column.minWidth();
            if ((total += widths[i]) > budget) {
                throw new IllegalArgumentException("Table cannot fit the minimum widths and padding in " + maxWidth);
            }
        }

        measure(widths, columns, headers);
        for (var cells : rows) measure(widths, columns, cells);
        shrink(widths, columns, budget);
        return widths;
    }

    private static void measure(int[] widths, List<Column> columns, List<String> cells) {
        for (int i = 0; i < widths.length; i++) {
            int max = columns.get(i).maxWidth();
            if (widths[i] == max) continue;
            for (String line : BREAK.split(clean(cells.get(i)), -1)) {
                widths[i] = Math.clamp(TextWidth.widthOf(line), widths[i], max);
                if (widths[i] == max) break;
            }
        }
    }

    // Cap the widest columns first. Binary search keeps work independent of
    // the number of characters to remove from an exceptionally long cell.
    private static void shrink(int[] widths, List<Column> columns, long budget) {
        int low = 0;
        int high = 0;
        long total = 0;
        for (int width : widths) {
            total += width;
            high = Math.max(high, width);
        }
        if (total <= budget) return;

        long used = 0;
        while (low < high) {
            int cap = low + (high - low + 1) / 2;
            long sum = 0;
            for (int i = 0; i < widths.length; i++) {
                sum += Math.clamp(cap, columns.get(i).minWidth(), widths[i]);
            }
            if (sum <= budget) {
                low = cap;
                used = sum;
            } else {
                high = cap - 1;
            }
        }
        for (int i = 0; i < widths.length; i++) {
            int limit = Math.max(low, columns.get(i).minWidth());
            if (widths[i] > limit) {
                if (limit == low && used < budget) {
                    limit++;
                    used++;
                }
                widths[i] = limit;
            }
        }
    }

    private void rule(StringBuilder out, int[] widths, String joins) {
        if (border.boxed()) out.append(joins.charAt(0));
        for (int i = 0; i < widths.length; i++) {
            if (i > 0) out.append(joins.charAt(joins.length() / 2));
            out.repeat(border.horizontal, widths[i] + 2 * padding);
        }
        if (border.boxed()) out.append(joins.charAt(2));
        out.append('\n');
    }

    private void row(StringBuilder out, List<Column> columns, int[] widths, List<String> cells) {
        var lines = new ArrayList<List<String>>(widths.length);
        int height = 1;
        for (int i = 0; i < widths.length; i++) {
            var cell = fit(clean(cells.get(i)), columns.get(i).overflow(), widths[i]);
            height = Math.max(height, cell.size());
            lines.add(cell);
        }
        for (int line = 0; line < height; line++) {
            if (border.boxed()) out.append(border.vertical);
            for (int i = 0; i < widths.length; i++) {
                if (i > 0) out.append(border.vertical);
                var cell = lines.get(i);
                String text = line < cell.size() ? cell.get(line) : "";
                int used = TextWidth.widthOf(text);
                int spare = widths[i] - used;
                if (spare < 0) {
                    text = "…";
                    used = 1;
                    spare = widths[i] - used;
                }
                int left = padding + switch (columns.get(i).alignment()) {
                    case LEFT -> 0;
                    case CENTER -> spare / 2;
                    case RIGHT -> spare;
                };
                int right = 2 * padding + spare - left;
                // A cell can absorb the adjacent space or, with no padding, the separator itself.
                if (used > 0 && text.charAt(0) > 0x7F && (left > 0 || border.boxed() || i > 0)
                    && TextWidth.widthOf(" " + text) == used) left++;
                if (used > 0 && text.charAt(text.length() - 1) > 0x7F
                    && (right > 0 || border.boxed() || i + 1 < widths.length)
                    && TextWidth.widthOf(text + " ") == used) right++;
                out.repeat(' ', left).append(text).repeat(' ', right);
            }
            if (border.boxed()) out.append(border.vertical);
            out.append('\n');
        }
    }

    private static List<String> fit(String text, Overflow overflow, int width) {
        if (overflow == Overflow.WRAP) return TextWidth.wrap(text, width);
        String marker = overflow == Overflow.ELLIPSIS ? "…" : "";
        String[] lines = BREAK.split(text, -1);
        for (int i = 0; i < lines.length; i++) {
            lines[i] = TextWidth.truncate(lines[i], width, marker);
        }
        return List.of(lines);
    }

    private static String clean(String text) {
        return CONTROLS.matcher(text).replaceAll("�").replace("\t", "    ");
    }

    private record Border(String top, String middle, String bottom, char horizontal, char vertical) {
        boolean boxed() {
            return !top.isEmpty();
        }
    }

    /**
     * Configures an immutable plain-text renderer.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private TableStyle style = TableStyle.SINGLE;
        private int padding = 1;
        private int maxWidth = Integer.MAX_VALUE;

        private Builder() {
        }

        /**
         * Sets the border style.
         *
         * @param style the desired style
         * @return this builder
         */
        public Builder style(TableStyle style) {
            this.style = requireNonNull(style, "style");
            return this;
        }

        /**
         * Sets the number of spaces on each side of every cell.
         *
         * @param spaces the padding per side
         * @return this builder
         * @throws IllegalArgumentException if negative
         */
        public Builder padding(int spaces) {
            if (spaces < 0) throw new IllegalArgumentException("Padding must be non-negative");
            padding = spaces;
            return this;
        }

        /**
         * Caps the entire table, including borders, padding and separators.
         * Wider columns shrink first, down to their individual minimum widths.
         *
         * @param width maximum display columns per line
         * @return this builder
         * @throws IllegalArgumentException if not positive
         */
        public Builder maxWidth(int width) {
            if (width < 1) throw new IllegalArgumentException("Maximum width must be positive");
            maxWidth = width;
            return this;
        }

        /**
         * Captures the current settings.
         *
         * @return a reusable renderer
         */
        public PlainTextTableRenderer build() {
            return new PlainTextTableRenderer(this);
        }
    }
}
