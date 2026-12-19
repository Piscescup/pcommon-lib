package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.collect.MapUtils;
import io.github.piscescup.pcommon.contract.diff.Difference;

import java.util.*;

import static java.util.Objects.requireNonNull;

/**
 * Immutable result of comparing the fields registered with an
 * {@link ObjectDiffer}.
 *
 * <p>Because both compared objects share the same registered field schema, only
 * modifications are reported; {@link #created()} and {@link #deleted()} always
 * return empty unmodifiable lists. Transitions to or from {@code null} are
 * recorded as modifications whenever the field's comparison policy treats the
 * values as different. Unchanged fields retain only their names, not their
 * values.
 *
 * <p>All returned {@link List} and {@link Set} views are unmodifiable shallow
 * snapshots in field registration order. {@link #equals(Object)} and
 * {@link #hashCode()} compare recorded {@link FieldChange} entries by field
 * name together with {@link #unchangedFields()}, ignoring registration order
 * and never invoking the original comparison predicates. {@link #toString()}
 * includes only counts, omitting field names and values.
 *
 * <p>Instances are thread-safe as long as the referenced field values remain
 * stable. Keep recorded values stable while using an {@code ObjectDiff} as a
 * key in a hash-based collection.
 *
 * <pre>{@code
 * record User(String name, int age) {}
 * var differ = ObjectDiffer.<User>builder()
 *         .field("name", User::name)
 *         .field("age", User::age)
 *         .build();
 * ObjectDiff diff = differ.diff(new User("Bob", 20), new User("Ben", 20));
 * diff.modifiedFields();                  // ["name"]
 * diff.unchangedFields();                 // ["age"]
 * diff.find("name").orElseThrow().after(); // "Ben"
 * }</pre>
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @see ObjectDiffer
 * @see FieldChange
 * @since 1.0.0
 */
public final class ObjectDiff implements Difference<FieldChange<?>> {
    private static final List<FieldChange<?>> EMPTY = Collections.unmodifiableList(Collections.emptyList());

    private final List<FieldChange<?>> modified;
    private final Map<String, FieldChange<?>> byName;
    private final Set<String> unchangedFields;

    ObjectDiff(List<? extends FieldChange<?>> modified, Set<String> unchangedFields) {
        this.modified = modified.isEmpty() ? EMPTY : Collections.unmodifiableList(new ArrayList<>(modified));
        byName = MapUtils.indexBy(this.modified, FieldChange::name);
        this.unchangedFields = Collections.unmodifiableSet(new LinkedHashSet<>(unchangedFields));
    }

    /**
     * {@return an empty list}
     */
    @Override
    public List<FieldChange<?>> created() {
        return EMPTY;
    }

    /**
     * {@return the original and new values of each changed field}
     */
    @Override
    public List<FieldChange<?>> modified() {
        return modified;
    }

    /**
     * {@return an empty list}
     */
    @Override
    public List<FieldChange<?>> deleted() {
        return EMPTY;
    }

    /**
     * {@return the names of fields whose values differed}
     */
    public Set<String> modifiedFields() {
        return byName.keySet();
    }

    /**
     * {@return the names of fields whose values were equivalent}
     */
    public Set<String> unchangedFields() {
        return unchangedFields;
    }

    /**
     * Looks up a modification by its exact field name.
     *
     * @param name the registered name
     * @return the change, or an empty optional for an unchanged or unknown field
     * @throws NullPointerException if the name is null
     */
    public Optional<FieldChange<?>> find(String name) {
        return Optional.ofNullable(byName.get(requireNonNull(name, "name")));
    }

    /**
     * Swaps the recorded values without invoking any extractors or comparisons.
     *
     * @return the reversed changes with the same field order and unchanged names
     */
    public ObjectDiff reverse() {
        return new ObjectDiff(modified.stream().map(FieldChange::reverse).toList(), unchangedFields);
    }

    /**
     * Compares the recorded {@link FieldChange} values by field name and
     * the set of unchanged names. The original comparison predicates are
     * never invoked.
     *
     * @param obj the object to compare with this result
     * @return whether both results contain the same changes and unchanged field names
     */
    @Override
    public boolean equals(Object obj) {
        return this == obj || obj instanceof ObjectDiff other
            && byName.equals(other.byName) && unchangedFields.equals(other.unchangedFields);
    }

    /**
     * {@return the order-independent hash of the recorded changes and unchanged field names}
     */
    @Override
    public int hashCode() {
        return 31 * byName.hashCode() + unchangedFields.hashCode();
    }

    /**
     * {@return a summary containing only the counts of modified and unchanged fields}
     */
    @Override
    public String toString() {
        return "ObjectDiff[modified=" + byName.size() + ", unchanged=" + unchangedFields.size() + "]";
    }
}
