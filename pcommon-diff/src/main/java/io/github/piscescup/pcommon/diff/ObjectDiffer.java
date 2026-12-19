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
 * <p>Nested comparisons qualify field names with dots. A null transition
 * is recorded at the parent path so it remains distinct from an object
 * whose individual fields happen to be null.
 *
 * @param <T> the type of objects to compare
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ObjectDiffer<T> {
    private final List<Field<T, ?>> fields;

    private final Set<String> paths;

    private ObjectDiffer(Collection<Field<T, ?>> fields, Set<String> paths) {
        this.fields = List.copyOf(fields);
        this.paths = Set.copyOf(paths);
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
        collect("", before, after, changes, unchanged);
        return new ObjectDiff(changes, unchanged);
    }

    private void collect(String prefix, T before, T after, List<FieldChange<?>> changes, Set<String> unchanged) {
        for (var field : fields) {
            field.collect(prefix + field.name, before, after, changes, unchanged);
        }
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
                               BiPredicate<? super V, ? super V> sameValue, ObjectDiffer<? super V> nested) {
        void collect(String path, T before, T after, List<FieldChange<?>> changes, Set<String> unchanged) {
            V oldValue = extract.apply(before);
            V newValue = extract.apply(after);
            if (nested != null && oldValue != null && newValue != null) {
                nested.collect(path + ".", oldValue, newValue, changes, unchanged);
            } else if (sameValue.test(oldValue, newValue)) {
                unchanged.add(path);
            } else {
                changes.add(new FieldChange<>(path, oldValue, newValue));
            }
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
        private final List<Field<T, ?>> fields = new ArrayList<>();
        private final Set<String> paths = new HashSet<>();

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
            reserve(name);
            fields.add(new Field<>(name, extract, sameValue, null));
            return this;
        }

        /**
         * Registers a nested comparison. Non-null children are compared by
         * the supplied differ, with paths such as {@code address.city}.
         * When either side is null, the parent path alone is reported as
         * changed or unchanged. The extractor runs once per side.
         *
         * <pre>{@code
         * var addresses = ObjectDiffer.<Address>builder().field("city", Address::city).build();
         * var users = ObjectDiffer.<User>builder().nested("address", User::address, addresses).build();
         * }</pre>
         *
         * @param name    the parent path
         * @param extract reads the possibly null child
         * @param differ  the reusable child comparison
         * @param <V>     the child type
         * @return this builder
         * @throws IllegalArgumentException if the name is blank or a generated path is already registered
         * @throws NullPointerException if any argument is null
         * @since 1.0.0
         */
        public <V> Builder<T> nested(String name, Function<? super T, ? extends V> extract,
                                      ObjectDiffer<? super V> differ) {
            FieldChange.requireName(name);
            requireNonNull(extract, "extract");
            requireNonNull(differ, "differ");
            var children = differ.paths.stream().map(path -> name + "." + path).toList();
            for (var path : children) {
                if (paths.contains(path)) throw new IllegalArgumentException("Duplicate field name " + path);
            }
            reserve(name);
            paths.addAll(children);
            fields.add(new Field<T, V>(name, extract,
                (a, b) -> a == null || b == null ? a == b : differ.equivalent(a, b), differ));
            return this;
        }

        private void reserve(String path) {
            if (!paths.add(path)) throw new IllegalArgumentException("Duplicate field name " + path);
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
            return new ObjectDiffer<>(fields, paths);
        }
    }
}
