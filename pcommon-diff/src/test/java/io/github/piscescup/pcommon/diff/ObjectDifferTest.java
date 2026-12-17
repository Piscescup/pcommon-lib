package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.Builder;
import io.github.piscescup.pcommon.contract.exception.IllegalBuilderConfigurationException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ObjectDifferTest {
    private record User(long id, String name, String email) {
    }

    @Test
    void comparesOnlyRegisteredFieldsAndWorksAsAKeyedCollectionPredicate() {
        var differ = ObjectDiffer.<User>builder()
            .field("name", User::name)
            .field("email", User::email, String::equalsIgnoreCase)
            .build();
        var bob = new User(1, "Bob", "b@example.com");
        var ben = new User(1, "Ben", "B@example.com");
        var ann = new User(2, "Ann", "A@example.com");
        assertTrue(differ.equivalent(bob, new User(3, "Bob", "B@example.com")));
        assertFalse(differ.equivalent(bob, ben));
        var changes = CollectionDiff.byKey(List.of(bob, ann), List.of(ben,
            new User(2, "Ann", "a@example.com")), User::id, differ::equivalent);
        assertIterableEquals(List.of(1L), changes.modified().identifiers());
        var edit = changes.modified().find(1L).orElseThrow();
        assertEquals(List.of(new FieldChange<>("name", "Bob", "Ben")),
            differ.diff(edit.before(), edit.after()).modified());
    }

    @Test
    void evaluatesEachSideOnceInOrderAndShortCircuitsOnlyForEquivalence() {
        var calls = new ArrayList<String>();
        var differ = ObjectDiffer.<String>builder()
            .field("first", s -> {
                    calls.add("first " + s);
                    return s;
                },
                (a, b) -> {
                    calls.add(a + "/" + b);
                    return a.equals(b);
                })
            .field("length", s -> {
                calls.add("length " + s);
                return s.length();
            })
            .build();
        assertFalse(differ.equivalent("a", "b"));
        assertEquals(List.of("first a", "first b", "a/b"), calls);
        calls.clear();
        var result = differ.diff("a", "b");
        assertEquals(List.of("first a", "first b", "a/b", "length a", "length b"), calls);
        assertIterableEquals(List.of("length"), result.unchangedFields());
        calls.clear();
        assertTrue(differ.equivalent("a", "a"));
        assertEquals(List.of("first a", "first a", "a/a", "length a", "length a"), calls);
    }

    @Test
    void passesNullValuesToCustomPredicatesAndUsesNullSafeDefaultEquality() {
        var before = new User(1, null, null);
        var after = new User(1, "Ann", "");
        var differ = ObjectDiffer.<User>builder()
            .field("name", User::name)
            .field("email", User::email, (a, b) -> a == null && "".equals(b))
            .build();
        var result = differ.diff(before, after);
        assertEquals(List.of(new FieldChange<>("name", null, "Ann")), result.modified());
        assertIterableEquals(List.of("email"), result.unchangedFields());
        var names = ObjectDiffer.<User>builder().field("name", User::name).build();
        assertTrue(names.diff(before, before).isEmpty());
        assertEquals(new FieldChange<>("name", "Ann", null), names.diff(after, before).modified().getFirst());
    }

    @Test
    void validatesConfigurationAndSnapshotsTheBuilderOnEachBuild() {
        var builder = ObjectDiffer.<User>builder();
        assertThrows(IllegalBuilderConfigurationException.class, builder::build);
        assertThrows(NullPointerException.class, () -> builder.field(null, User::name));
        assertThrows(NullPointerException.class, () -> builder.field("name", null));
        assertThrows(NullPointerException.class, () -> builder.field("name", User::name, null));
        assertThrows(IllegalArgumentException.class, () -> builder.field(" \t", User::name));
        Builder<ObjectDiffer<User>> factory = builder.field("name", User::name);
        var original = factory.build();
        assertThrows(IllegalArgumentException.class, () -> builder.field("name", User::id));
        var extended = builder.field("Name", User::email).build();
        var before = new User(1, "Ann", "a");
        var after = new User(2, "Ann", "b");
        assertTrue(original.equivalent(before, after));
        assertIterableEquals(List.of("Name"), extended.diff(before, after).modifiedFields());
    }

    @Test
    void rejectsNullObjectsBeforeExtractionAndPropagatesCallbackFailures() {
        var failure = new IllegalStateException();
        var differ = ObjectDiffer.<String>builder().field("broken", s -> {
            throw failure;
        }).build();
        assertThrows(NullPointerException.class, () -> differ.diff(null, "a"));
        assertThrows(NullPointerException.class, () -> differ.diff("a", null));
        assertThrows(NullPointerException.class, () -> differ.equivalent(null, null));
        assertThrows(NullPointerException.class, () -> differ.equivalent("a", null));
        assertSame(failure, assertThrows(IllegalStateException.class, () -> differ.diff("a", "a")));
        var invalid = ObjectDiffer.<String>builder()
            .field("broken", String::length, (a, b) -> {
                throw failure;
            }).build();
        assertSame(failure, assertThrows(IllegalStateException.class, () -> invalid.equivalent("a", "a")));
    }
}
