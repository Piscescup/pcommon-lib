package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Function;

import static java.util.Objects.requireNonNull;

/**
 * A reusable comparison of explicitly selected fields. Each field has a
 * name, a value extractor and its own equality policy. Extractors may also
 * compute values. No reflection is used.
 *
 * <pre>{@code
 * record User(long id, String name, String email) {}
 * var differ = ObjectDiffer.<User>builder()
 *         .field("name", User::name)
 *         .field("email", User::email, String::equalsIgnoreCase)
 *         .build();
 * var before = new User(1, "Bob", "b@example.com");
 * var after = new User(1, "Ben", "B@example.com");
 * var changes = differ.diff(before, after);
 * changes.modifiedFields(); // [name]
 * changes.find("name").orElseThrow().after(); // Ben
 * }</pre>
 *
 * <p>Both objects must be non-null. For each visited field, the extractor
 * runs once on the original object and once on the new object, in that
 * order. The predicate receives both values, including any nulls. Exceptions
 * from either callback propagate to the caller.
 *
 * @param <T> the type of objects to compare
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ObjectDiffer<T> {
    private final List<Field<T, ?>> fields;

    private ObjectDiffer(Collection<Field<T, ?>> fields) {
        this.fields = List.copyOf(fields);
    }

    /**
     * Starts a comparison with no registered fields.
     *
     * @param <T> the type of objects to compare
     * @return a new builder
     */
    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    /**
     * Compares all registered fields in registration order.
     *
     * @param before the original object
     * @param after  the new object
     * @return a shallow snapshot of the changes and the names of unchanged fields
     * @throws NullPointerException if either object is null
     */
    public ObjectDiff diff(T before, T after) {
        requireNonNull(before, "before");
        requireNonNull(after, "after");
        var changes = new ArrayList<FieldChange<?>>();
        var unchanged = new LinkedHashSet<String>();
        for (var field : fields) {
            var change = field.change(before, after);
            if (change == null) unchanged.add(field.name());
            else changes.add(change);
        }
        return new ObjectDiff(changes, unchanged);
    }

    /**
     * Tests fields in registration order, stopping at the first difference
     * without building a result. The method reference {@code differ::equivalent}
     * can serve as the item predicate for
     * {@link CollectionDiff#byKey(Iterable, Iterable, Function, BiPredicate) CollectionDiff.byKey}.
     *
     * @param before the original object
     * @param after  the new object
     * @return whether all registered fields are equivalent
     * @throws NullPointerException if either object is null
     */
    public boolean equivalent(T before, T after) {
        requireNonNull(before, "before");
        requireNonNull(after, "after");
        for (var field : fields) {
            if (!field.equivalent(before, after)) return false;
        }
        return true;
    }

    private record Field<T, V>(String name, Function<? super T, ? extends V> extract,
                               BiPredicate<? super V, ? super V> sameValue) {
        FieldChange<V> change(T before, T after) {
            V oldValue = extract.apply(before);
            V newValue = extract.apply(after);
            return sameValue.test(oldValue, newValue) ? null : new FieldChange<>(name, oldValue, newValue);
        }

        boolean equivalent(T before, T after) {
            return sameValue.test(extract.apply(before), extract.apply(after));
        }
    }

    /**
     * Registers fields in comparison order. Names are case-sensitive and
     * retained exactly as supplied.
     *
     * @param <T> the type of objects to compare
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    public static final class Builder<T> implements io.github.piscescup.pcommon.contract.Builder<ObjectDiffer<T>> {
        private final Map<String, Field<T, ?>> fields = new LinkedHashMap<>();

        private Builder() {
        }

        /**
         * Compares a field using {@link Objects#equals(Object, Object)}.
         *
         * @param name    the unique field name
         * @param extract reads the field from an object
         * @param <V>     the field value type
         * @return this builder
         * @throws NullPointerException     if any argument is null
         * @throws IllegalArgumentException if the name is blank or already registered
         */
        public <V> Builder<T> field(String name, Function<? super T, ? extends V> extract) {
            return field(name, extract, Objects::equals);
        }

        /**
         * Compares a field using a custom predicate. If the extractor can
         * return null, the predicate must accept null values.
         *
         * @param name      the unique field name
         * @param extract   reads the field from an object
         * @param sameValue returns true if the original and new values are equivalent
         * @param <V>       the field value type
         * @return this builder
         * @throws NullPointerException     if any argument is null
         * @throws IllegalArgumentException if the name is blank or already registered
         */
        public <V> Builder<T> field(String name, Function<? super T, ? extends V> extract,
                                    BiPredicate<? super V, ? super V> sameValue) {
            FieldChange.requireName(name);
            requireNonNull(extract, "extract");
            requireNonNull(sameValue, "sameValue");
            if (fields.putIfAbsent(name, new Field<>(name, extract, sameValue)) != null) {
                throw new IllegalArgumentException("Duplicate field name " + name);
            }
            return this;
        }

        /**
         * Captures the registered fields. Later builder calls leave existing
         * comparisons unchanged.
         *
         * @return a reusable comparison
         * @throws IllegalBuilderConfigurationException if no fields have been registered
         */
        @Override
        public ObjectDiffer<T> build() {
            if (fields.isEmpty()) throw IllegalBuilderConfigurationException.missing("field");
            return new ObjectDiffer<>(fields.values());
        }
    }
}
