package io.github.piscescup.pcommon.config;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;

/**
 * Expands winning source entries during a single configuration build.
 *
 * <p>Resolved entries are shared across references. The active path detects
 * cycles, and cached heights keep the nesting bound independent of source
 * order. Raw assignment histories stay untouched.
 *
 * @implNote Each builder invocation owns a separate expansion context.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class ConfigInterpolation {
    private final Map<String, ConfigEntry> entries;
    private final int maxDepth;
    private final int maxLength;
    private final Map<String, ConfigEntry> resolved = new HashMap<>();
    private final Map<String, Integer> heights = new HashMap<>();
    private final LinkedHashSet<String> active = new LinkedHashSet<>();

    ConfigInterpolation(Map<String, ConfigEntry> entries, int maxDepth, int maxLength) {
        this.entries = entries;
        this.maxDepth = maxDepth;
        this.maxLength = maxLength;
    }

    /**
     * Resolves every winning entry, including forward references.
     *
     * @return the new entries in the original order
     * @throws IllegalArgumentException for invalid syntax, missing keys, cycles or exceeded limits
     */
    Map<String, ConfigEntry> expand() {
        var result = new LinkedHashMap<String, ConfigEntry>();
        for (String key : entries.keySet()) result.put(key, resolve(key));
        return result;
    }

    private ConfigEntry resolve(String key) {
        if (resolved.containsKey(key)) return resolved.get(key);
        if (!active.add(key)) {
            throw new IllegalArgumentException("Circular reference: " + String.join(" -> ", active) + " -> " + key);
        }
        if (active.size() > maxDepth) throw tooDeep(key);
        ConfigEntry raw = entries.get(key);
        String input = raw.value();
        int start = input.indexOf("${");
        int height = 1;
        ConfigEntry value = raw;
        if (start >= 0) {
            var result = new StringBuilder();
            var references = new LinkedHashMap<String, ConfigOrigin.Source>();
            int offset = 0;
            while (start >= 0) {
                append(result, input, offset, start, key);
                int end = input.indexOf('}', start + 2);
                if (end < 0) throw malformed(key);
                String body = input.substring(start + 2, end);
                int colon = body.indexOf(':');
                String name = colon < 0 ? body : body.substring(0, colon);
                if (name.isEmpty() || body.contains("${")) throw malformed(key);
                if (entries.containsKey(name)) {
                    var reference = resolve(name);
                    height = Math.max(height, 1 + heights.get(name));
                    if (height > maxDepth) throw tooDeep(key);
                    references.put(name, reference.origin());
                    append(result, reference.value(), 0, reference.value().length(), key);
                } else if (colon >= 0) {
                    append(result, body, colon + 1, body.length(), key);
                } else {
                    throw new IllegalArgumentException("Missing reference '" + name + "' in " + key);
                }
                offset = end + 1;
                start = input.indexOf("${", offset);
            }
            append(result, input, offset, input.length(), key);
            var origin = raw.origin();
            value = new ConfigEntry(result.toString(), new SourceSnapshot(
                origin.sourceName(), origin.originalKey(), origin.attributes(), references));
        }
        active.remove(key);
        resolved.put(key, value);
        heights.put(key, height);
        return value;
    }

    private void append(StringBuilder output, String input, int start, int end, String key) {
        if (end - start > maxLength - output.length()) {
            throw new IllegalArgumentException("Interpolation length exceeded for " + key);
        }
        output.append(input, start, end);
    }

    private static IllegalArgumentException malformed(String key) {
        return new IllegalArgumentException("Invalid placeholder in " + key);
    }

    private static IllegalArgumentException tooDeep(String key) {
        return new IllegalArgumentException("Interpolation depth exceeded for " + key);
    }
}
