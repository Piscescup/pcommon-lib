package io.github.piscescup.pcommon.collect;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.Predicate;

import static io.github.piscescup.pcommon.lang.validation.NullValidation.requireNonNull;

/**
 * Searches and counts elements in encounter order. Each search needs at most
 * one iterator and stops as soon as the result is known.
 *
 * <pre>{@code
 * var words = List.of("red", "blue", "red");
 * CollectionUtils.findFirst(words, word -> word.length() > 3); // Optional[blue]
 * CollectionUtils.frequencyMap(words);                         // {red=2, blue=1}
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 *                Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class CollectionUtils {
    private CollectionUtils() {}

    /**
     * Tests whether a collection is absent or contains no elements.
     *
     * @param collection the collection, possibly null
     * @return true for a null or empty collection
     */
    public static boolean isEmpty(Collection<?> collection) {
        return collection == null || collection.isEmpty();
    }

    /**
     * Supplies an empty collection for a missing input. A non-null input
     * is returned unchanged, including its mutability.
     *
     * @param collection the collection, possibly null
     * @param <T> the element type
     * @return the original collection or an unmodifiable empty list
     */
    public static <T> Collection<T> emptyIfNull(Collection<T> collection) {
        return collection == null ? List.of() : collection;
    }

    /**
     * Finds the first matching element. The predicate receives every element
     * up to and including the match, even if an element is null.
     *
     * @param elements the elements to search
     * @param predicate the condition to test
     * @param <T> the element type
     * @return the first match, or an empty optional if no element matches
     * @throws NullPointerException if either argument or the first match is null
     */
    public static <T> Optional<T> findFirst(Iterable<? extends T> elements, Predicate<? super T> predicate) {
        requireNonNull(elements, "elements");
        requireNonNull(predicate, "predicate");
        for (T element : elements) {
            if (predicate.test(element)) return Optional.of(element);
        }
        return Optional.empty();
    }

    /**
     * Requires exactly one element. Does not consume the second element
     * when the input contains more than one.
     *
     * @param elements the elements to inspect
     * @param <T> the element type
     * @return the sole element, possibly null
     * @throws NullPointerException if the input is null
     * @throws NoSuchElementException if the input is empty
     * @throws IllegalArgumentException if the input contains multiple elements
     */
    public static <T> T onlyElement(Iterable<? extends T> elements) {
        Iterator<? extends T> iterator = requireNonNull(elements, "elements").iterator();
        if (!iterator.hasNext()) throw new NoSuchElementException("Expected one element but found none");
        T element = iterator.next();
        if (iterator.hasNext()) throw new IllegalArgumentException("Expected one element but found multiple");
        return element;
    }

    /**
     * Counts equal elements, including null, in order of first occurrence.
     *
     * @param elements the elements to count
     * @param <T> the element type
     * @return an unmodifiable map from each distinct element to its count
     * @throws NullPointerException if the input is null
     */
    public static <T> Map<T, Long> frequencyMap(Iterable<? extends T> elements) {
        requireNonNull(elements, "elements");
        Map<T, Long> counts = new LinkedHashMap<>();
        for (T element : elements) {
            counts.merge(element, 1L, Long::sum);
        }
        return Collections.unmodifiableMap(counts);
    }
}
