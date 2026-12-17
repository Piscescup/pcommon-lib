package io.github.piscescup.pcommon.diff;

import io.github.piscescup.pcommon.diff.change.Modification;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class CollectionDiffTest {
    private record User(long id, String name, int version) {
    }

    @Test
    void matchesByIdentifierAndLetsTheCallerChooseWhichFieldsMatter() {
        var before = List.of(new User(1, "A", 1), new User(2, "B", 1), new User(3, "C", 1));
        var after = List.of(new User(3, "C", 2), new User(2, "new", 2), new User(4, "D", 1));
        var allFields = CollectionDiff.byKey(before, after, User::id);
        assertIterableEquals(List.of(3L, 2L), allFields.modified().identifiers());
        assertTrue(CollectionDiff.byKey(before, before.reversed(), User::id).isEmpty());

        var extracted = new ArrayList<Long>();
        var diff = CollectionDiff.byKey(before, after, user -> {
            extracted.add(user.id());
            return user.id();
        }, (a, b) -> a.name().equals(b.name()));
        assertEquals(List.of(1L, 2L, 3L, 3L, 2L, 4L), extracted);
        assertEquals(Map.of(4L, after.getLast()), diff.created().asMap());
        assertEquals(Map.of(1L, before.getFirst()), diff.deleted().asMap());
        assertIterableEquals(List.of(new Modification<>(2L, before.get(1), after.get(1))), diff.modified());
        assertEquals(3, diff.size());
    }

    @Test
    void acceptsOneNullIdentifierButRejectsDuplicatesBeforeComparing() {
        var users = List.of(new User(1, "one", 1));
        var duplicates = List.of(users.getFirst(), new User(1, "different", 2));
        assertThrows(IllegalArgumentException.class, () -> CollectionDiff.byKey(duplicates, users, User::id));
        assertThrows(IllegalArgumentException.class, () -> CollectionDiff.byKey(users, duplicates, User::id,
            (a, b) -> fail("Must validate both indexes first")));
        var withNull = Arrays.asList(null, "x");
        var diff = CollectionDiff.byKey(List.of("x"), withNull, Function.identity());
        assertTrue(diff.created().find(null).isPresent());
        assertNull(diff.created().find(null).orElseThrow().item());
        assertThrows(IllegalArgumentException.class,
            () -> CollectionDiff.byKey(List.of("x"), withNull, _ -> null));
    }

    @Test
    void countsOccurrencesIncludingNullAndTreatsAbsenceAsCreationOrDeletion() {
        var before = Arrays.asList("A", "A", null, "D", "D", "E");
        var after = Arrays.asList(null, "B", "A", "B", "E", null);
        MapDiff<String, Long> counts = CollectionDiff.byCount(before, after);
        assertEquals(Map.of("B", 2L), counts.created().asMap());
        assertEquals(Map.of("D", 2L), counts.deleted().asMap());
        assertIterableEquals(List.of(new Modification<>(null, 1L, 2L), new Modification<>("A", 2L, 1L)),
            counts.modified());
        assertEquals(4L, counts.size());
        assertTrue(CollectionDiff.byCount(before, before.reversed()).isEmpty());
    }

    @Test
    void validatesAllArgumentsBeforeReadingEitherIterable() {
        Iterable<User> unreadable = () -> {
            throw new AssertionError("Unexpected iteration");
        };
        assertThrows(NullPointerException.class, () -> CollectionDiff.byKey(null, unreadable, User::id));
        assertThrows(NullPointerException.class, () -> CollectionDiff.byKey(unreadable, null, User::id));
        assertThrows(NullPointerException.class, () -> CollectionDiff.byKey(unreadable, unreadable, null));
        assertThrows(NullPointerException.class, () -> CollectionDiff.byKey(unreadable, unreadable, User::id, null));
        assertThrows(NullPointerException.class, () -> CollectionDiff.byCount(null, unreadable));
        assertThrows(NullPointerException.class, () -> CollectionDiff.byCount(unreadable, null));
    }

    @Test
    void acceptsDifferentSubtypesAndWiderCallbacks() {
        Function<Number, Integer> key = Number::intValue;
        MapDiff<Number, Number> result = CollectionDiff.byKey(List.of(1), List.of(1L), key, Objects::equals);
        assertEquals(1L, result.modified().find(1).orElseThrow().after());
        assertTrue(CollectionDiff.byKey(List.of(), List.of(new User(7, "new", 1)), User::id)
            .created().containsIdentifier(7L));
    }
}
