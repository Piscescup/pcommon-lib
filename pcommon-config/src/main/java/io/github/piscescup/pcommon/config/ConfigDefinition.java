package io.github.piscescup.pcommon.config;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static io.github.piscescup.pcommon.config.ConfigResolution.Stage.CONVERSION;
import static io.github.piscescup.pcommon.config.ConfigResolution.Stage.VALIDATION;
import static java.util.Objects.requireNonNull;

/**
 * Reusable rules for reading one configuration key. A definition describes
 * how to interpret a key independently of the sources in a {@link Config}.
 * Each modifier returns a new definition. Callbacks and default objects are
 * retained by reference, so use immutable defaults and stateless callbacks
 * when sharing definitions.
 *
 * <pre>{@code
 * var port = ConfigDefinition.integer("server.port")
 *     .withDefault(8080)
 *     .validate(value -> value >= 1 && value <= 65535, "expected a TCP port");
 * var timeout = ConfigDefinition.of("server.timeout", Duration::parse);
 * }</pre>
 *
 * <p>Input normalization and blank handling are opt-in. A mapping runs
 * after all validation rules registered before it. Later rules apply to
 * the new type. A typed default applies at the stage that declares it.
 *
 * @param <T> the non-null value type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ConfigDefinition<T> {
    private record Rule<T>(Predicate<? super T> predicate, String message) {}

    private final String key;
    private final Function<ConfigEntry, ConfigResolution<T>> reader;
    private final Supplier<T> defaultValue;
    private final List<Rule<T>> rules;
    private final boolean blankAsMissing;

    private ConfigDefinition(String key, Function<ConfigEntry, ConfigResolution<T>> reader,
                             Supplier<T> defaultValue, List<Rule<T>> rules, boolean blankAsMissing) {
        this.key = key;
        this.reader = reader;
        this.defaultValue = defaultValue;
        this.rules = rules;
        this.blankAsMissing = blankAsMissing;
    }

    /**
     * Defines a required key with a custom converter. The converter receives
     * the exact winning string, including whitespace and empty strings.
     * A null result or a runtime exception is a conversion failure.
     *
     * @param key the mapped key
     * @param converter the conversion to apply on each resolution
     * @param <T> the requested type
     * @return a definition with no default or validation rules
     * @throws NullPointerException if either argument is null
     */
    public static <T> ConfigDefinition<T> of(String key, Function<? super String, ? extends T> converter) {
        requireNonNull(key, "key");
        requireNonNull(converter, "converter");
        return new ConfigDefinition<>(key, entry -> entry == null
            ? new ConfigResolution.Missing<>(key)
            : convert(key, entry.origin(), () -> converter.apply(entry.value())), null, List.of(), false);
    }

    /**
     * Preserves the entire input string.
     *
     * @param key the mapped key
     * @return a required string definition
     */
    public static ConfigDefinition<String> string(String key) {
        return of(key, Function.identity());
    }

    /**
     * Parses decimal text with {@link Integer#valueOf(String)}.
     *
     * @param key the mapped key
     * @return a required integer definition
     */
    public static ConfigDefinition<Integer> integer(String key) {
        return of(key, Integer::valueOf);
    }

    /**
     * Accepts only {@code true} and {@code false}, ignoring ASCII case.
     * Unrecognized values are conversion failures.
     *
     * @param key the mapped key
     * @return a required boolean definition
     */
    public static ConfigDefinition<Boolean> bool(String key) {
        return of(key, text -> {
            if (matchesAsciiToken(text, "true")) return true;
            if (matchesAsciiToken(text, "false")) return false;
            throw new IllegalArgumentException("Expected true or false");
        });
    }

    /**
     * Parses a signed decimal long.
     *
     * @param key the mapped key
     * @return a required definition
     * @since 1.0.0
     */
    public static ConfigDefinition<Long> longValue(String key) {
        return of(key, Long::valueOf);
    }

    /**
     * Parses a floating-point number using {@link Double#valueOf(String)}.
     *
     * @param key the mapped key
     * @return a required definition
     * @since 1.0.0
     */
    public static ConfigDefinition<Double> doubleValue(String key) {
        return of(key, Double::valueOf);
    }

    /**
     * Parses an arbitrary-precision decimal integer.
     *
     * @param key the mapped key
     * @return a required definition
     * @since 1.0.0
     */
    public static ConfigDefinition<BigInteger> bigInteger(String key) {
        return of(key, BigInteger::new);
    }

    /**
     * Parses an exact decimal number directly from its text.
     *
     * @param key the mapped key
     * @return a required definition
     * @since 1.0.0
     */
    public static ConfigDefinition<BigDecimal> bigDecimal(String key) {
        return of(key, BigDecimal::new);
    }

    /**
     * Parses an ISO-8601 duration using {@link Duration#parse(CharSequence)}.
     *
     * @param key the mapped key
     * @return a required definition
     * @since 1.0.0
     */
    public static ConfigDefinition<Duration> duration(String key) {
        return of(key, Duration::parse);
    }

    /**
     * Parses a path on the default file system without accessing the file.
     *
     * @param key the mapped key
     * @return a required definition
     * @since 1.0.0
     */
    public static ConfigDefinition<Path> path(String key) {
        return of(key, Path::of);
    }

    /**
     * Parses a URI reference using {@link URI#create(String)}.
     *
     * @param key the mapped key
     * @return a required definition
     * @since 1.0.0
     */
    public static ConfigDefinition<URI> uri(String key) {
        return of(key, URI::create);
    }

    /**
     * Matches an enum constant by its exact declared name.
     *
     * @param key      the mapped key
     * @param enumType the declaring enum class
     * @param <E>      the enum type
     * @return a required enum definition
     * @since 1.0.0
     */
    public static <E extends Enum<E>> ConfigDefinition<E> enumeration(String key, Class<E> enumType) {
        return enumeration(key, enumType, false);
    }

    /**
     * Matches an enum name, optionally folding ASCII letters only.
     * Ambiguous names are rejected when creating the definition.
     *
     * @param key        the mapped key
     * @param enumType   the declaring enum class
     * @param ignoreCase whether to ignore ASCII case
     * @param <E>        the enum type
     * @return a required enum definition
     * @throws IllegalArgumentException if the class is invalid or names collide
     * @since 1.0.0
     */
    public static <E extends Enum<E>> ConfigDefinition<E> enumeration(
        String key, Class<E> enumType, boolean ignoreCase
    ) {
        if (!enumType.isEnum()) throw new IllegalArgumentException("Expected an enum declaration");
        if (!ignoreCase) return of(key, text -> Enum.valueOf(enumType, text));
        var constants = new LinkedHashMap<String, E>();
        for (var value : enumType.getEnumConstants()) {
            if (constants.put(asciiLowercase(value.name()), value) != null) {
                throw new IllegalArgumentException("Ambiguous enum names in " + enumType.getName());
            }
        }
        return of(key, text -> {
            var constant = constants.get(asciiLowercase(text));
            if (constant == null) throw new IllegalArgumentException("Unknown enum name");
            return constant;
        });
    }

    private static String asciiLowercase(String text) {
        var result = text.toCharArray();
        for (int i = 0; i < result.length; i++) {
            if (result[i] >= 'A' && result[i] <= 'Z') result[i] += 'a' - 'A';
        }
        return new String(result);
    }

    /**
     * Splits a value on a literal delimiter, preserving whitespace and empty
     * items.
     *
     * @param key       the mapped key
     * @param delimiter a nonempty literal separator
     * @return a definition producing an unmodifiable list
     * @since 1.0.0
     */
    public static ConfigDefinition<List<String>> list(String key, String delimiter) {
        return list(key, delimiter, false, false);
    }

    /**
     * Splits on a literal delimiter.
     * Trimming is applied before the empty-item check.
     *
     * @param key         the mapped key
     * @param delimiter   a nonempty literal separator
     * @param trim        whether to strip whitespace around each item
     * @param ignoreEmpty whether to omit empty items
     * @return a definition producing an unmodifiable list
     * @throws IllegalArgumentException if the delimiter is empty
     * @since 1.0.0
     */
    public static ConfigDefinition<List<String>> list(
        String key, String delimiter, boolean trim, boolean ignoreEmpty
    ) {
        if (delimiter.isEmpty()) throw new IllegalArgumentException("Empty delimiter");
        return of(key, text -> {
            var items = new ArrayList<String>();
            int start = 0;
            while (true) {
                int end = text.indexOf(delimiter, start);
                String item = end < 0 ? text.substring(start) : text.substring(start, end);
                if (trim) item = item.strip();
                if (!ignoreEmpty || !item.isEmpty()) items.add(item);
                if (end < 0) return List.copyOf(items);
                start = end + delimiter.length();
            }
        });
    }

    /**
     * Splits a value on a literal delimiter, preserving whitespace and empty
     * items and retaining the first occurrence of each item.
     *
     * @param key       the mapped key
     * @param delimiter a nonempty literal separator
     * @return a definition producing an unmodifiable set
     * @since 1.0.0
     */
    public static ConfigDefinition<Set<String>> set(String key, String delimiter) {
        return set(key, delimiter, false, false);
    }

    /**
     * Splits on a literal delimiter and removes duplicates in encounter order.
     * Trimming is applied before the empty-item check.
     *
     * @param key         the mapped key
     * @param delimiter   a nonempty literal separator
     * @param trim        whether to strip whitespace around each item
     * @param ignoreEmpty whether to omit empty items
     * @return a definition producing an unmodifiable set
     * @throws IllegalArgumentException if the delimiter is empty
     * @since 1.0.0
     */
    public static ConfigDefinition<Set<String>> set(
        String key, String delimiter, boolean trim, boolean ignoreEmpty
    ) {
        return list(key, delimiter, trim, ignoreEmpty)
            .map(items -> Collections.unmodifiableSet(new LinkedHashSet<>(items)));
    }

    private static boolean matchesAsciiToken(String text, String lowercase) {
        if (text.length() != lowercase.length()) return false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c > 0x7f || Character.toLowerCase(c) != lowercase.charAt(i)) return false;
        }
        return true;
    }

    /**
     * {@return the mapped configuration key}
     */
    public String key() {
        return key;
    }

    /**
     * Obtains the typed default without running validation rules. Querying
     * a mapped default evaluates its mapper and propagates any exception.
     *
     * @return the typed default, empty when a supplied value is required
     */
    public Optional<T> defaultValue() {
        return defaultValue == null ? Optional.empty() : Optional.of(defaultValue.get());
    }

    /**
     * Sets or replaces the fallback for a missing key. A fallback skips string
     * conversion and passes through the same validation rules on resolution.
     *
     * @param value the typed fallback
     * @return a new definition with this default
     * @throws NullPointerException if the value is null
     */
    public ConfigDefinition<T> withDefault(T value) {
        requireNonNull(value, "value");
        return new ConfigDefinition<>(key, entry -> entry == null
            ? new ConfigResolution.Success<>(key, value, new ConfigOrigin.Definition(key))
            : reader.apply(entry), () -> value, rules, blankAsMissing);
    }

    /**
     * Appends a validation rule. Rules run in registration order and stop at the
     * first rejection or runtime exception. A message can appear in exceptions
     * and should describe the rule without revealing configuration values.
     *
     * @param predicate a predicate accepting valid values
     * @param message the diagnostic description for this rule
     * @return a new definition with the additional rule
     * @throws NullPointerException if either argument is null
     */
    public ConfigDefinition<T> validate(Predicate<? super T> predicate, String message) {
        var copy = new ArrayList<>(rules);
        copy.add(new Rule<>(requireNonNull(predicate, "predicate"), requireNonNull(message, "message")));
        return new ConfigDefinition<>(key, reader, defaultValue, List.copyOf(copy), blankAsMissing);
    }

    /**
     * Strips leading and trailing whitespace from the winning string before
     * conversion. Typed defaults and the raw assignment history are unchanged.
     *
     * @return a definition with input normalization enabled
     * @since 1.0.0
     */
    public ConfigDefinition<T> trim() {
        return new ConfigDefinition<>(key, entry -> reader.apply(entry == null ? null
            : new ConfigEntry(entry.value().strip(), entry.origin())), defaultValue, rules, blankAsMissing);
    }

    /**
     * Treats a blank winning value as absent, selecting a definition default
     * if present. Earlier source assignments remain overridden.
     *
     * @return a definition with explicit blank handling
     * @since 1.0.0
     */
    public ConfigDefinition<T> blankAsMissing() {
        return new ConfigDefinition<>(key, reader, defaultValue, rules, true);
    }

    /**
     * Converts the successful result of this definition, including a selected
     * default. Previous validation failures retain their original stage and
     * origin. A null mapper result or runtime exception is a conversion failure.
     *
     * @param mapper the transformation to apply to a successful value
     * @param <R>    the new type
     * @return a definition that performs the additional conversion lazily
     * @throws NullPointerException if the mapper is null
     * @since 1.0.0
     */
    public <R> ConfigDefinition<R> map(Function<? super T, ? extends R> mapper) {
        requireNonNull(mapper, "mapper");
        return new ConfigDefinition<>(key, entry -> switch (resolve(entry)) {
            case ConfigResolution.Success<T> success ->
                convert(key, success.origin(), () -> mapper.apply(success.value()));
            case ConfigResolution.Missing<T> ignored -> new ConfigResolution.Missing<>(key);
            case ConfigResolution.Failure<T> failure -> new ConfigResolution.Failure<>(
                key, failure.origin(), failure.stage(), failure.message(), failure.cause());
        }, defaultValue == null ? null : () -> mapper.apply(defaultValue.get()), List.of(), blankAsMissing);
    }

    private static <T> ConfigResolution<T> convert(String key, ConfigOrigin origin, Supplier<? extends T> converter) {
        try {
            return new ConfigResolution.Success<>(key, requireNonNull(converter.get(), "Converter returned null"), origin);
        } catch (RuntimeException failure) {
            return new ConfigResolution.Failure<>(key, origin, CONVERSION,
                "Could not convert the supplied value", Optional.of(failure));
        }
    }

    ConfigResolution<T> resolve(ConfigEntry entry) {
        if (blankAsMissing && entry != null && entry.value().isBlank()) entry = null;
        var result = reader.apply(entry);
        if (!(result instanceof ConfigResolution.Success<T> success)) return result;
        T value = success.value();
        ConfigOrigin origin = success.origin();
        for (var rule : rules) {
            try {
                if (!rule.predicate().test(value)) {
                    return new ConfigResolution.Failure<>(key, origin, VALIDATION,
                        rule.message(), Optional.empty());
                }
            } catch (RuntimeException failure) {
                return new ConfigResolution.Failure<>(key, origin, VALIDATION,
                    rule.message(), Optional.of(failure));
            }
        }
        return success;
    }

    @Override
    public String toString() {
        return "ConfigDefinition[key=" + key + ", hasDefault=" + (defaultValue != null)
            + ", rules=" + rules.size() + "]";
    }
}
