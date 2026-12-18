package io.github.piscescup.pcommon.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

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
 * @param <T> the non-null value type
 * @since 1.0.0
 */
public final class ConfigDefinition<T> {
    private record Rule<T>(Predicate<? super T> predicate, String message) {}

    private final String key;
    private final Function<? super String, ? extends T> converter;
    private final Optional<T> defaultValue;
    private final List<Rule<T>> rules;

    private ConfigDefinition(String key, Function<? super String, ? extends T> converter,
                             Optional<T> defaultValue, List<Rule<T>> rules) {
        this.key = key;
        this.converter = converter;
        this.defaultValue = defaultValue;
        this.rules = rules;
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
        return new ConfigDefinition<>(requireNonNull(key, "key"), requireNonNull(converter, "converter"),
            Optional.empty(), List.of());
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
     * {@return the typed default, empty when a supplied value is required}
     */
    public Optional<T> defaultValue() {
        return defaultValue;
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
        return new ConfigDefinition<>(key, converter, Optional.of(value), rules);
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
        return new ConfigDefinition<>(key, converter, defaultValue, List.copyOf(copy));
    }

    ConfigResolution<T> resolve(ConfigProperty property) {
        T value;
        ConfigOrigin origin;
        if (property == null) {
            if (defaultValue.isEmpty()) {
                return new ConfigResolution.Missing<>(key);
            }
            value = defaultValue.get();
            origin = new ConfigOrigin.Definition(key);
        } else {
            origin = property.origin();
            try {
                value = requireNonNull(converter.apply(property.value()), "Converter returned null");
            } catch (RuntimeException failure) {
                return new ConfigResolution.Failure<>(key, origin, CONVERSION,
                    "Could not convert the supplied value", Optional.of(failure));
            }
        }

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
        return new ConfigResolution.Success<>(key, value, origin);
    }

    @Override
    public String toString() {
        return "ConfigDefinition[key=" + key + ", hasDefault=" + defaultValue.isPresent()
            + ", rules=" + rules.size() + "]";
    }
}
