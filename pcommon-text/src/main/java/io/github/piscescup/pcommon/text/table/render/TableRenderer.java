package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.table.TextTable;

/**
 * Converts a table snapshot to text. Renderers can read the column metadata
 * and formatted cells without having to access the original data source.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
@FunctionalInterface
public interface TableRenderer {
    /**
     * Renders the table in the chosen output format.
     *
     * @param table the table to render
     * @return the rendered text
     */
    String render(TextTable table);
}
