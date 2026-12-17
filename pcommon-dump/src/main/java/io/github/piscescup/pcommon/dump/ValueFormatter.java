package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.dump.DumpNode.ValueNode;

import java.io.File;
import java.net.URI;
import java.net.URL;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalAmount;
import java.util.Currency;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Captures literal text for scalar values. Custom formatters take precedence
 * over built-in formats and over object and container inspection.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class ValueFormatter {
    private static final Pattern GRAPHEME = Pattern.compile("\\X");

    private ValueFormatter() {
    }

    /**
     * Formats a non-null value without calling arbitrary object string methods.
     *
     * @param value    the original value
     * @param typeName the short runtime type name
     * @param options  the current inspection settings
     * @return the captured scalar, or null if the value needs structural inspection
     */
    static ValueNode format(Object value, String typeName, DumpOptions options) {
        var formats = options.formatters();
        var formatter = formats.get(value.getClass());
        if (formatter == null) {
            for (var entry : formats.entrySet()) {
                if (entry.getKey().isInstance(value)) {
                    formatter = entry.getValue();
                    break;
                }
            }
        }
        String text;
        if (formatter != null) {
            text = formatter.apply(value);
        } else if (value instanceof Enum<?> constant) {
            text = constant.name();
        } else if (value instanceof Class<?> type) {
            text = type.getTypeName();
        } else if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean
            || value instanceof Character || value instanceof TemporalAccessor || value instanceof TemporalAmount
            || value instanceof Date || value instanceof ZoneId || value instanceof UUID || value instanceof URI
            || value instanceof URL || value instanceof File || value instanceof Path || value instanceof Locale
            || value instanceof Currency || value instanceof Pattern) {
            text = value.toString();
        } else {
            return null;
        }
        return new ValueNode(typeName, truncate(text == null ? "null" : text, options.maxStringLength()),
            value instanceof Number && formatter == null);
    }

    // Stop after the first omitted grapheme, even for very long input.
    private static String truncate(String text, int limit) {
        if (text.length() <= limit) return text;
        var clusters = GRAPHEME.matcher(text);
        for (int index = 1; clusters.find(); index++) {
            if (index == limit && clusters.end() < text.length()) {
                return text.substring(0, clusters.start()) + "…";
            }
        }
        return text;
    }
}
