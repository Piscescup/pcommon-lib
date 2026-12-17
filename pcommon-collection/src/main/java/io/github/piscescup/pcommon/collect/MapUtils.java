package io.github.piscescup.pcommon.collect;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Predicate;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Builds indexes and transforms maps in encounter order. Each result is an
 * unmodifiable shallow snapshot. Changes to the source container do not affect
 * the result, but the keys and values themselves are shared.
 *
 * <p>Null elements, keys and values are passed to callbacks unchanged. Results
 * allow null keys and values and use {@link LinkedHashMap} key equality.</p>
 *
 * <pre>{@code
 * var words = MapUtils.indexBy(List.of("red", "blue"), String::length);
 * MapUtils.invert(words);                         // {red=3, blue=4}
 * MapUtils.mapValues(words, String::toUpperCase); // {3=RED, 4=BLUE}
 * MapUtils.filterKeys(words, size -> size > 3);   // {4=blue}
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class MapUtils {
    private MapUtils() {
    }

    /**
     * Indexes each element by its extracted key. Each key must be unique,
     * including a possible null key.
     *
     * @param elements     the elements to index
     * @param keyExtractor the function that computes a key for each element
     * @param <T>          the element type
     * @param <K>          the key type
     * @return an unmodifiable index in encounter order
     * @throws NullPointerException     if the source or key extractor is null
     * @throws IllegalArgumentException if two elements produce the same key
     */
    public static <T, K> Map<K, T> indexBy(
        Iterable<? extends T> elements, Function<? super T, ? extends K> keyExtractor
    ) {
        requireNonNull(elements, "elements");
        requireNonNull(keyExtractor, "keyExtractor");
        Map<K, T> result = new LinkedHashMap<>();
        for (T element : elements) {
            putUnique(result, keyExtractor.apply(element), element);
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Indexes elements in order of the first occurrence of each key. For each
     * duplicate, the merge function receives the current value and the incoming
     * element, in that order. A null result remains associated with the key and
     * participates in later merges.
     *
     * <pre>{@code
     * MapUtils.indexBy(List.of("one", "to", "two"), String::length,
     *         (first, next) -> first + "," + next); // {3=one,two, 2=to}
     * }</pre>
     *
     * @param elements      the elements to index
     * @param keyExtractor  the function that computes a key for each element
     * @param mergeFunction the function that combines values for duplicate keys
     * @param <T>           the element and merged value type
     * @param <K>           the key type
     * @return an unmodifiable index in first-key encounter order
     * @throws NullPointerException if the source or either function is null
     */
    public static <T, K> Map<K, T> indexBy(
        Iterable<? extends T> elements,
        Function<? super T, ? extends K> keyExtractor,
        BinaryOperator<T> mergeFunction
    ) {
        requireNonNull(elements, "elements");
        requireNonNull(keyExtractor, "keyExtractor");
        requireNonNull(mergeFunction, "mergeFunction");
        Map<K, T> result = new LinkedHashMap<>();
        for (T element : elements) {
            K key = keyExtractor.apply(element);
            T value = result.containsKey(key) ? mergeFunction.apply(result.get(key), element) : element;
            result.put(key, value);
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Exchanges keys and values, requiring each source value to be unique.
     *
     * @param source the map to invert
     * @param <K>    the source key type
     * @param <V>    the source value type
     * @return an unmodifiable inverse in source entry order
     * @throws NullPointerException     if the source is null
     * @throws IllegalArgumentException if two entries have the same value
     */
    public static <K, V> Map<V, K> invert(Map<? extends K, ? extends V> source) {
        requireNonNull(source, "source");
        Map<V, K> result = new LinkedHashMap<>();
        source.forEach((key, value) -> putUnique(result, value, key));
        return Collections.unmodifiableMap(result);
    }

    /**
     * Transforms each key while retaining its associated value.
     *
     * @param source the map to transform
     * @param mapper the function to apply to each key
     * @param <K>    the source key type
     * @param <V>    the value type
     * @param <R>    the result key type
     * @return an unmodifiable map with the new keys in source entry order
     * @throws NullPointerException     if the source or mapper is null
     * @throws IllegalArgumentException if two keys map to the same key
     */
    public static <K, V, R> Map<R, V> mapKeys(
        Map<? extends K, ? extends V> source, Function<? super K, ? extends R> mapper
    ) {
        requireNonNull(source, "source");
        requireNonNull(mapper, "mapper");
        Map<R, V> result = new LinkedHashMap<>();
        source.forEach((key, value) -> putUnique(result, mapper.apply(key), value));
        return Collections.unmodifiableMap(result);
    }

    /**
     * Transforms each value while retaining its key. A duplicate key is
     * rejected before the mapper is called for that entry.
     *
     * @param source the map to transform
     * @param mapper the function to apply to each value
     * @param <K>    the key type
     * @param <V>    the source value type
     * @param <R>    the result value type
     * @return an unmodifiable map with the new values in source entry order
     * @throws NullPointerException     if the source or mapper is null
     * @throws IllegalArgumentException if two source keys are equal in the result map
     */
    public static <K, V, R> Map<K, R> mapValues(
        Map<? extends K, ? extends V> source, Function<? super V, ? extends R> mapper
    ) {
        requireNonNull(source, "source");
        requireNonNull(mapper, "mapper");
        Map<K, R> result = new LinkedHashMap<>();
        source.forEach((key, value) -> {
            requireUniqueKey(result, key);
            result.put(key, mapper.apply(value));
        });
        return Collections.unmodifiableMap(result);
    }

    /**
     * Keeps the entries whose keys satisfy the predicate.
     *
     * @param source    the map to filter
     * @param predicate the condition to test on each key
     * @param <K>       the key type
     * @param <V>       the value type
     * @return an unmodifiable map of matching entries in source order
     * @throws NullPointerException     if the source or predicate is null
     * @throws IllegalArgumentException if two retained keys are equal in the result map
     */
    public static <K, V> Map<K, V> filterKeys(
        Map<? extends K, ? extends V> source, Predicate<? super K> predicate
    ) {
        requireNonNull(source, "source");
        requireNonNull(predicate, "predicate");
        Map<K, V> result = new LinkedHashMap<>();
        source.forEach((key, value) -> {
            if (predicate.test(key)) putUnique(result, key, value);
        });
        return Collections.unmodifiableMap(result);
    }

    /**
     * Keeps the entries whose values satisfy the predicate.
     *
     * @param source    the map to filter
     * @param predicate the condition to test on each value
     * @param <K>       the key type
     * @param <V>       the value type
     * @return an unmodifiable map of matching entries in source order
     * @throws NullPointerException     if the source or predicate is null
     * @throws IllegalArgumentException if two retained keys are equal in the result map
     */
    public static <K, V> Map<K, V> filterValues(
        Map<? extends K, ? extends V> source, Predicate<? super V> predicate
    ) {
        requireNonNull(source, "source");
        requireNonNull(predicate, "predicate");
        Map<K, V> result = new LinkedHashMap<>();
        source.forEach((key, value) -> {
            if (predicate.test(value)) putUnique(result, key, value);
        });
        return Collections.unmodifiableMap(result);
    }

    private static <K, V> void putUnique(Map<K, V> result, K key, V value) {
        requireUniqueKey(result, key);
        result.put(key, value);
    }

    private static <K> void requireUniqueKey(Map<K, ?> result, K key) {
        if (result.containsKey(key)) throw new IllegalArgumentException("Duplicate key " + key);
    }
}
