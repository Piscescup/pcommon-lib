package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.FieldChange;
import io.github.piscescup.pcommon.diff.ObjectDiff;
import io.github.piscescup.pcommon.diff.change.Modification;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Replays selected {@link ObjectDiff} changes on an immutable object. A reader
 * resolves field paths and a writer returns a new object for each change.
 * Both callbacks are explicit and may handle dotted field paths.
 *
 * <pre>{@code
 * record User(long id, String name) {}
 * var differ = ObjectDiffer.<User>builder().field("name", User::name).build();
 * var diff = differ.diff(new User(1, "Ann"), new User(1, "Ana"));
 * ObjectPatch<User> patch = ObjectPatch.from(diff, (user, path) -> user.name(),
 *     (user, change) -> new User(user.id(), (String) change.after()));
 * User updated = patch.applyTo(new User(2, "Ann")); // User(2, "Ana")
 * }</pre>
 *
 * <p>Callbacks must leave their inputs unchanged. The writer must update only
 * the indicated field. Values are retained by reference. Strict checks use
 * {@link Objects#equals(Object, Object)} on the original target, even when
 * the comparison used custom equality. Unselected fields are never read.
 *
 * @implNote Strict and skip modes check every affected field before making
 * any writer call. Overwrite bypasses the reader completely.
 * @param <T> the immutable object type
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
public final class ObjectPatch<T> implements Patch<T> {
    private final ObjectDiff difference;
    private final BiFunction<? super T, String, ?> reader;
    private final BiFunction<? super T, ? super FieldChange<?>, ? extends T> writer;

    private ObjectPatch(ObjectDiff difference, BiFunction<? super T, String, ?> reader,
                        BiFunction<? super T, ? super FieldChange<?>, ? extends T> writer) {
        this.difference = Objects.requireNonNull(difference, "difference");
        this.reader = Objects.requireNonNull(reader, "reader");
        this.writer = Objects.requireNonNull(writer, "writer");
    }

    /**
     * Binds a field comparison to explicit accessors.
     *
     * @param difference the changes to apply
     * @param reader     reads a path on the original target
     * @param writer     returns a new object containing the change's after value
     * @param <T>        the target type
     * @return a reusable patch
     */
    public static <T> ObjectPatch<T> from(ObjectDiff difference, BiFunction<? super T, String, ?> reader,
                                           BiFunction<? super T, ? super FieldChange<?>, ? extends T> writer) {
        return new ObjectPatch<>(difference, reader, writer);
    }

    /**
     * Checks all selected fields without writing.
     *
     * @param target the current object
     * @return true if every changed field has its recorded starting value
     */
    public boolean canApplyTo(T target) {
        return conflicts(target).isEmpty();
    }

    /**
     * Locates the paths whose current values differ from the expected values.
     *
     * @param target the current object
     * @return immutable conflicts in field registration order
     */
    public List<PatchConflict<String, Object>> conflicts(T target) {
        Objects.requireNonNull(target, "target");
        var conflicts = new ArrayList<PatchConflict<String, Object>>();
        for (var field : difference.modified()) {
            Object actual = reader.apply(target, field.name());
            if (!Objects.equals(field.before(), actual)) {
                var change = new Modification<String, Object>(field.name(), field.before(), field.after());
                conflicts.add(new PatchConflict<>(change, true, actual));
            }
        }
        return List.copyOf(conflicts);
    }

    /**
     * Applies the patch under the strict policy.
     *
     * @param target the current object
     * @return the updated object, or the same target for an empty patch
     * @throws PatchConflictException if any change conflicts
     */
    @Override
    public T applyTo(T target) {
        return applyTo(target, ConflictPolicy.FAIL);
    }

    /**
     * Rebuilds the object in field registration order.
     *
     * @param target the current object
     * @param policy the handling of mismatched starting values
     * @return the updated object
     * @throws PatchConflictException for conflicts under {@link ConflictPolicy#FAIL}
     * @throws NullPointerException if the writer returns null or either argument is null
     */
    public T applyTo(T target, ConflictPolicy policy) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(policy, "policy");
        var skipped = new java.util.HashSet<String>();
        if (policy != ConflictPolicy.OVERWRITE) {
            var conflicts = conflicts(target);
            if (policy == ConflictPolicy.FAIL && !conflicts.isEmpty()) throw new PatchConflictException(conflicts);
            for (var conflict : conflicts) skipped.add(conflict.identifier());
        }
        T result = target;
        for (var change : difference.modified()) {
            if (!skipped.contains(change.name())) {
                result = Objects.requireNonNull(writer.apply(result, change), "writer result");
            }
        }
        return result;
    }

    /**
     * Inverts each field change, retaining the same accessors.
     *
     * @return the inverse patch
     */
    @Override
    public ObjectPatch<T> reverse() {
        return new ObjectPatch<>(difference.reverse(), reader, writer);
    }
}
