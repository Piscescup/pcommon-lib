package io.github.piscescup.pcommon.dump;

import java.util.List;
import java.util.OptionalInt;

/**
 * A captured value. Nodes retain only strings, scalar metadata and other
 * snapshots. In particular, no source object, getter or exception is retained.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
sealed interface DumpNode {
    /**
     * {@return the display name of the captured type}
     */
    String typeName();

    /**
     * A scalar or a collapsed value.
     *
     * @param typeName the display type, or an empty string for a limit marker
     * @param text     the literal text before output escaping
     * @param numeric  whether the unformatted value supports numeric alignment
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record ValueNode(String typeName, String text, boolean numeric) implements DumpNode {
    }

    /**
     * A property of a captured object.
     *
     * @param name     the display label after any renaming
     * @param typeName the declared property type, or an empty string for a limit marker
     * @param value    the captured property value
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record PropertyNode(String name, String typeName, DumpNode value) {
    }

    /**
     * Readable properties in display order, including any failed reads.
     *
     * @param typeName   the object type
     * @param properties the selected properties in display order
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record ObjectNode(String typeName, List<PropertyNode> properties) implements DumpNode {
        /**
         * Copies the property list into an immutable list.
         *
         * @param typeName   the object type
         * @param properties the selected properties in display order
         */
        public ObjectNode {
            properties = List.copyOf(properties);
        }
    }

    /**
     * A sequence prefix. A truncated sequence may have an unknown total size.
     *
     * @param typeName  the display type of the sequence
     * @param elements  the captured prefix in encounter order
     * @param totalSize the exact size if known without reading past the prefix
     * @param truncated whether inspection stopped before establishing that all elements were read
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record CollectionNode(String typeName, List<DumpNode> elements, OptionalInt totalSize,
                          boolean truncated) implements DumpNode {
        /**
         * Copies the sequence prefix into an immutable list.
         *
         * @param typeName  the display type of the sequence
         * @param elements  the captured prefix in encounter order
         * @param totalSize the exact size if known without reading past the prefix
         * @param truncated whether inspection stopped before establishing that all elements were read
         */
        public CollectionNode {
            elements = List.copyOf(elements);
        }
    }

    /**
     * A map entry whose key and value may themselves be structured.
     *
     * @param key   the captured entry key
     * @param value the captured entry value
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record EntryNode(DumpNode key, DumpNode value) {
    }

    /**
     * A snapshot of map entries in encounter order.
     *
     * @param typeName  the display type of the map
     * @param entries   the captured entry prefix
     * @param totalSize the exact size if known without reading past the prefix
     * @param truncated whether inspection stopped before establishing that all entries were read
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record MapNode(String typeName, List<EntryNode> entries, OptionalInt totalSize,
                   boolean truncated) implements DumpNode {
        /**
         * Copies the entry prefix into an immutable list.
         *
         * @param typeName  the display type of the map
         * @param entries   the captured entry prefix
         * @param totalSize the exact size if known without reading past the prefix
         * @param truncated whether inspection stopped before establishing that all entries were read
         */
        public MapNode {
            entries = List.copyOf(entries);
        }
    }

    /**
     * An identity reference to a value on the active inspection path.
     *
     * @param typeName   the referenced type
     * @param targetPath the ancestor path starting at {@code $}, using logical names and zero-based indices
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record ReferenceNode(String typeName, String targetPath) implements DumpNode {
    }

    /**
     * A failed read or conversion. Exception messages and stack traces are discarded.
     *
     * @param typeName the short name of the exception type
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record ErrorNode(String typeName) implements DumpNode {
    }
}
