package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.contract.diff.Diffable;
import io.github.piscescup.pcommon.diff.change.Modification;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class CollectionSnapshotTest {
    private record User(long id, String name) {
    }

    @Test
    void comparesCapturedIndexesIndependentlyOfOrderAndCaptureFunctions() {
        var source = Arrays.asList("x", null);
        var snapshot = CollectionSnapshot.capture(source, Function.identity());
        var reordered = CollectionSnapshot.capture(source.reversed(), Function.identity(), Function.identity());
        assertEquals(snapshot, reordered);
        assertEquals(snapshot.hashCode(), reordered.hashCode());
        assertEquals("CollectionSnapshot[size=2]", snapshot.toString());
        assertNotEquals(snapshot, null);
        assertNotEquals(snapshot, CollectionSnapshot.capture(source, Function.identity(), _ -> "changed"));
        assertNotEquals(snapshot, CollectionSnapshot.capture(source, s -> s == null ? null : "other"));

        var map = MapSnapshot.capture(snapshot.entries());
        assertNotEquals(snapshot, map);
        assertNotEquals(map, snapshot);
    }

    @Test
    void indexesEachItemOnceAndReusesTheSnapshotWithDifferentComparisonRules() {
        var users = new ArrayList<>(List.of(new User(2, "Tom"), new User(1, "Bob")));
        var extracted = new ArrayList<Long>();
        var before = CollectionSnapshot.capture(users, user -> {
            extracted.add(user.id());
            return user.id();
        });
        assertSame(users.getFirst(), before.entries().get(2L));
        users.clear();
        var after = CollectionSnapshot.capture(List.of(new User(1, "BOB"), new User(3, "Sam")), User::id);

        Diffable<CollectionSnapshot<Long, User>, MapDiff<Long, User>> baseline = before;
        var diff = baseline.diff(after);
        assertIterableEquals(List.of(2L, 1L), before.entries().keySet());
        assertThrows(UnsupportedOperationException.class, before.entries()::clear);
        assertIterableEquals(List.of(3L), diff.created().identifiers());
        assertIterableEquals(List.of(1L), diff.modified().identifiers());
        assertIterableEquals(List.of(2L), diff.deleted().identifiers());
        var byName = before.diff(after, (a, b) -> a.name().equalsIgnoreCase(b.name()));
        assertTrue(byName.modified().isEmpty());
        assertEquals(2L, byName.size());
        assertEquals(List.of(2L, 1L), extracted);
    }

    @Test
    void copiesEachItemBeforeAdvancingAnIteratorThatReusesItsBuffer() {
        var buffer = new StringBuilder();
        var iterator = List.of("a", "bb", "ccc").stream().map(text -> {
            buffer.setLength(0);
            return buffer.append(text);
        }).iterator();
        Iterable<StringBuilder> source = () -> iterator;
        var snapshot = CollectionSnapshot.capture(source, StringBuilder::length, StringBuilder::toString);
        buffer.setLength(0);
        assertEquals(Map.of(1, "a", 2, "bb", 3, "ccc"), snapshot.entries());
        assertIterableEquals(List.of("a", "bb", "ccc"), snapshot.entries().values());
        assertThrows(UnsupportedOperationException.class,
            () -> snapshot.entries().entrySet().iterator().next().setValue("new"));
    }

    @Test
    void extractsIdentifiersBeforeCopyingAndPreservesNullItemsAndIdentifiers() {
        var calls = new ArrayList<String>();
        var source = Arrays.asList(null, "abc");
        CollectionSnapshot<String, Integer> before = CollectionSnapshot.capture(source, value -> {
            calls.add("id:" + value);
            return value;
        }, value -> {
            calls.add("copy:" + value);
            return value == null ? null : value.length();
        });
        var after = CollectionSnapshot.capture(source, Function.identity(), _ -> 0);
        assertIterableEquals(List.of(new Modification<>(null, null, 0), new Modification<>("abc", 3, 0)),
            before.diff(after).modified());
        assertEquals(List.of("id:null", "copy:null", "id:abc", "copy:abc"), calls);
    }

    @Test
    void rejectsDuplicateIdentifiersEvenWhenTheFirstCopyWasNull() {
        var repeated = List.of(new User(1, "first"), new User(1, "second"));
        assertThrows(IllegalArgumentException.class, () -> CollectionSnapshot.capture(repeated, User::id));
        assertThrows(IllegalArgumentException.class, () -> CollectionSnapshot.capture(repeated, _ -> null, _ -> null));
    }

    @Test
    void validatesCallbacksBeforeReadingTheSourceAndPropagatesFailures() {
        Iterable<User> unreadable = () -> {
            throw new AssertionError("Unexpected iteration");
        };
        assertThrows(NullPointerException.class, () -> CollectionSnapshot.capture(null, User::id));
        assertThrows(NullPointerException.class, () -> CollectionSnapshot.capture(unreadable, null));
        assertThrows(NullPointerException.class, () -> CollectionSnapshot.capture(null, User::id, User::name));
        assertThrows(NullPointerException.class, () -> CollectionSnapshot.capture(unreadable, null, User::name));
        assertThrows(NullPointerException.class, () -> CollectionSnapshot.capture(unreadable, User::id, null));
        var empty = CollectionSnapshot.capture(List.of(), User::id);
        assertThrows(NullPointerException.class, () -> empty.diff(null));
        assertThrows(NullPointerException.class, () -> empty.diff(empty, null));
        var failure = new IllegalStateException();
        assertSame(failure, assertThrows(IllegalStateException.class,
            () -> CollectionSnapshot.capture(List.of("a"), Function.identity(), _ -> {
                throw failure;
            })));
    }
}
