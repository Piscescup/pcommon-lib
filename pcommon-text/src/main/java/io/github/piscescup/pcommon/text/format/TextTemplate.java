package io.github.piscescup.pcommon.text.format;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Immutable, pre-parsed text with named variables. A placeholder such as
 * {@code ${name:Guest}} uses its default only when the resolved value is null.
 * A backslash escapes the opening delimiter or another backslash. Values and
 * defaults are inserted literally, without expression evaluation or recursion.
 *
 * <pre>{@code
 * var greeting = TextTemplate.of("Hello, ${name:Guest}!");
 * greeting.render(Map.of("name", "Java")); // Hello, Java!
 * greeting.render(Map.of());               // Hello, Guest!
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class TextTemplate {
    private sealed interface Token {
    }

    private record Literal(String text) implements Token {
    }

    private record Variable(String name, String fallback) implements Token {
    }

    private final List<Token> tokens;
    private final Set<String> names;
    private final Set<String> required;

    private TextTemplate(String source, String prefix, String suffix) {
        Objects.requireNonNull(source, "source");
        List<Token> parsed = new ArrayList<>();
        StringBuilder literal = new StringBuilder();
        for (int i = 0; i < source.length(); ) {
            if (source.charAt(i) == '\\') {
                if (source.startsWith(prefix, i + 1)) {
                    literal.append(prefix);
                    i += prefix.length() + 1;
                    continue;
                }
                if (source.startsWith("\\\\", i)) {
                    literal.append('\\');
                    i += 2;
                    continue;
                }
            }
            if (!source.startsWith(prefix, i)) {
                literal.append(source.charAt(i++));
                continue;
            }
            if (!literal.isEmpty()) {
                parsed.add(new Literal(literal.toString()));
                literal.setLength(0);
            }
            int start = i + prefix.length();
            int end = source.indexOf(suffix, start);
            if (end < 0) throw new IllegalArgumentException("Unclosed placeholder at index " + i);
            String body = source.substring(start, end);
            if (body.contains(prefix)) throw new IllegalArgumentException("Nested placeholder at index " + i);
            int colon = body.indexOf(':');
            String name = (colon < 0 ? body : body.substring(0, colon)).strip();
            if (name.isEmpty()) throw new IllegalArgumentException("Empty variable name at index " + i);
            String fallback = colon < 0 ? null : body.substring(colon + 1);
            parsed.add(new Variable(name, fallback));
            i = end + suffix.length();
        }
        if (!literal.isEmpty()) parsed.add(new Literal(literal.toString()));
        tokens = List.copyOf(parsed);
        var all = new LinkedHashSet<String>();
        var mandatory = new LinkedHashSet<String>();
        for (Token token : tokens) {
            if (token instanceof Variable(var name, var fallback)) {
                all.add(name);
                if (fallback == null) mandatory.add(name);
            }
        }
        names = Collections.unmodifiableSet(all);
        var ordered = new LinkedHashSet<>(all);
        ordered.retainAll(mandatory);
        required = Collections.unmodifiableSet(ordered);
    }

    /**
     * Parses text using {@code ${name}} and {@code ${name:default}} placeholders.
     * Names are stripped of surrounding whitespace. Default text preserves whitespace.
     *
     * @param source the template text
     * @return the compiled template
     * @throws IllegalArgumentException for missing names, nested or unclosed placeholders
     */
    public static TextTemplate of(String source) {
        return builder().build(source);
    }

    /**
     * {@return a new builder with the default delimiters}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Lists distinct variables, including those with defaults. Escaped
     * delimiters are treated as literal text.
     *
     * @return immutable names in order of first appearance
     * @since 1.0.0
     */
    public Set<String> placeholderNames() {
        return names;
    }

    /**
     * Lists names for which at least one occurrence has no default.
     *
     * @return immutable required names in order of first appearance
     * @since 1.0.0
     */
    public Set<String> requiredPlaceholderNames() {
        return required;
    }

    /**
     * Checks the supplied values without formatting them. Null and absent
     * values are both missing. Empty strings are present.
     *
     * @param values the named values
     * @return an immutable ordered set of missing required names
     * @since 1.0.0
     */
    public Set<String> missingVariables(Map<String, ?> values) {
        Objects.requireNonNull(values, "values");
        var missing = new LinkedHashSet<>(required);
        missing.removeIf(name -> values.get(name) != null);
        return Collections.unmodifiableSet(missing);
    }

    /**
     * Validates every required name before formatting any values. Extra keys
     * are ignored and defaults follow {@link #render(Map)}.
     *
     * @param values the named values, stable during this call
     * @return the rendered text
     * @throws IllegalArgumentException listing all missing required names
     * @since 1.0.0
     */
    public String renderStrict(Map<String, ?> values) {
        var missing = missingVariables(values);
        if (!missing.isEmpty()) {
            throw new IllegalArgumentException("Missing variables " + String.join(", ", missing));
        }
        return render(values);
    }

    /**
     * Looks up each variable in the supplied map.
     *
     * @param values the named values
     * @return the rendered text
     * @throws IllegalArgumentException if a required variable is missing or null
     */
    public String render(Map<String, ?> values) {
        Objects.requireNonNull(values, "values");
        return render(values::get);
    }

    /**
     * Calls the resolver once per placeholder, in order.
     *
     * @param resolver the variable lookup function, returning null for a missing value
     * @return the rendered text
     * @throws IllegalArgumentException if a required variable is missing or null
     */
    public String render(Function<? super String, ?> resolver) {
        Objects.requireNonNull(resolver, "resolver");
        StringBuilder result = new StringBuilder();
        for (Token token : tokens) {
            switch (token) {
                case Literal(var text) -> result.append(text);
                case Variable(var name, var fallback) -> {
                    Object value = resolver.apply(name);
                    if (value == null && fallback == null) {
                        throw new IllegalArgumentException("Missing variable " + name);
                    }
                    result.append(value == null ? fallback : value);
                }
            }
        }
        return result.toString();
    }

    /**
     * Configures literal delimiters for subsequently parsed templates.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder {
        private String prefix = "${";
        private String suffix = "}";

        private Builder() {
        }

        /**
         * Changes the opening delimiter.
         *
         * @param prefix the nonempty opening delimiter
         * @return this builder
         * @throws IllegalArgumentException if empty or starting with the escape character
         */
        public Builder prefix(String prefix) {
            if (prefix.isEmpty() || prefix.startsWith("\\")) {
                throw new IllegalArgumentException("Invalid opening delimiter");
            }
            this.prefix = prefix;
            return this;
        }

        /**
         * Changes the closing delimiter.
         *
         * @param suffix the nonempty closing delimiter
         * @return this builder
         * @throws IllegalArgumentException if empty
         */
        public Builder suffix(String suffix) {
            if (suffix.isEmpty()) throw new IllegalArgumentException("Empty closing delimiter");
            this.suffix = suffix;
            return this;
        }

        /**
         * Parses a template using the current delimiter settings.
         *
         * @param source the template text
         * @return an independent immutable template
         * @throws IllegalArgumentException for missing names, nested or unclosed placeholders
         */
        public TextTemplate build(String source) {
            return new TextTemplate(source, prefix, suffix);
        }
    }
}
