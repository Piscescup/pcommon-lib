package io.github.piscescup.pcommon.diff.patch;

import io.github.piscescup.pcommon.diff.FieldChange;
import io.github.piscescup.pcommon.diff.ObjectDiffer;
import io.github.piscescup.pcommon.diff.SetDiff;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class MembershipAndObjectPatchTest {
    @Test
    void preservesSetOrderAndNullsWithoutMutatingTargets() {
        var before = new LinkedHashSet<>(Arrays.asList(null, "keep", "remove"));
        var after = new LinkedHashSet<>(List.of("keep", "add", "last"));
        var patch = SetDiff.between(before, after).toPatch();
        assertTrue(patch.canApplyTo(before));
        assertTrue(patch.conflicts(before).isEmpty());
        var target = new LinkedHashSet<>(before);
        target.add("extra");
        var result = patch.applyTo(target);
        assertEquals(List.of("keep", "extra", "add", "last"), List.copyOf(result));
        assertEquals(target, patch.reverse().applyTo(result));
        assertTrue(target.contains(null));
        assertThrows(UnsupportedOperationException.class, result::clear);
        assertFalse(patch.canApplyTo(after));
        assertEquals(4, assertThrows(PatchConflictException.class, () -> patch.applyTo(after)).conflicts().size());
        assertEquals(Arrays.asList("add", "last", null, "remove"),
            patch.conflicts(after).stream().map(PatchConflict::identifier).toList());
        for (var policy : List.of(ConflictPolicy.SKIP, ConflictPolicy.OVERWRITE)) {
            assertEquals(after, patch.applyTo(Set.of("add", "keep", "remove"), policy));
        }
        var identity = Collections.newSetFromMap(new IdentityHashMap<String, Boolean>());
        identity.add(new String("same"));
        identity.add(new String("same"));
        assertThrows(IllegalArgumentException.class, () -> patch.applyTo(identity));
        assertThrows(NullPointerException.class, () -> SetPatch.from(null));
    }

    record Address(String city, String zip) {}
    record User(String name, Address address) {}
    record Envelope(User user) {}

    private static final ObjectDiffer<Address> ADDRESSES = ObjectDiffer.<Address>builder()
        .field("city", Address::city).field("zip", Address::zip, String::equalsIgnoreCase).build();
    private static final ObjectDiffer<User> USERS = ObjectDiffer.<User>builder()
        .field("name", User::name).nested("address", User::address, ADDRESSES).build();

    @Test
    void qualifiesNestedLeavesAndKeepsParentNullsDistinct() {
        var reads = new AtomicInteger();
        var differ = ObjectDiffer.<Envelope>builder().nested("user", e -> {
            reads.incrementAndGet();
            return e.user();
        }, USERS).build();
        var a = new Envelope(new User("a", new Address("X", "z")));
        var b = new Envelope(new User("a", new Address("Y", "Z")));
        var diff = differ.diff(a, b);
        assertEquals(2, reads.get());
        assertEquals(List.of("user.name", "user.address.zip"), List.copyOf(diff.unchangedFields()));
        assertEquals(List.of(new FieldChange<>("user.address.city", "X", "Y")), diff.modified());
        assertFalse(differ.equivalent(a, b));
        assertTrue(differ.equivalent(a, a));
        var missing = new Envelope(new User("a", null));
        assertEquals(new FieldChange<>("user.address", null, a.user.address),
            differ.diff(missing, a).find("user.address").orElseThrow());
        assertEquals(differ.diff(a, missing).reverse(), differ.diff(missing, a));
        assertTrue(differ.equivalent(missing, missing));
        assertFalse(differ.equivalent(missing, b));
        assertFalse(differ.equivalent(b, missing));
        assertTrue(differ.diff(missing, missing).unchangedFields().contains("user.address"));
    }

    @Test
    void rejectsPathCollisionsInEitherOrderWithoutChangingTheBuilder() {
        var builder = ObjectDiffer.<User>builder().field("address.city", User::name);
        assertThrows(IllegalArgumentException.class, () -> builder.nested("address", User::address, ADDRESSES));
        builder.field("address", User::address);
        var nested = ObjectDiffer.<User>builder().nested("address", User::address, ADDRESSES);
        assertThrows(IllegalArgumentException.class, () -> nested.field("address.zip", User::name));
        assertThrows(IllegalArgumentException.class, () -> nested.nested(" ", User::address, ADDRESSES));
        assertThrows(NullPointerException.class, () -> nested.nested("a", User::address, null));
        assertThrows(NullPointerException.class, () -> nested.nested("a", null, ADDRESSES));
    }

    @Test
    void validatesAllFieldsBeforeRebuildingAndPreservesUnrelatedValues() {
        var a = new User("first", new Address("X", "1"));
        var b = new User("next", new Address("Y", "1"));
        var writes = new AtomicInteger();
        var reads = new AtomicInteger();
        ObjectPatch<User> patch = ObjectPatch.from(USERS.diff(a, b), (u, path) -> {
            reads.incrementAndGet();
            return path.equals("name") ? u.name : u.address.city;
        }, (u, change) -> {
            writes.incrementAndGet();
            String value = (String) change.after();
            return change.name().equals("name") ? new User(value, u.address)
                : new User(u.name, new Address(value, u.address.zip));
        });
        assertTrue(patch.canApplyTo(a));
        assertFalse(patch.canApplyTo(b));
        var failure = assertThrows(PatchConflictException.class, () -> patch.applyTo(b));
        assertEquals(2, failure.conflicts().size());
        assertEquals(0, writes.get());
        assertEquals(b, patch.applyTo(a));
        assertEquals(a, patch.reverse().applyTo(b));
        var changed = new User("other", new Address("X", "2"));
        assertEquals(new User("other", new Address("Y", "2")), patch.applyTo(changed, ConflictPolicy.SKIP));
        reads.set(0);
        assertEquals(new User("next", new Address("Y", "2")), patch.applyTo(changed, ConflictPolicy.OVERWRITE));
        assertEquals(0, reads.get());
        ObjectPatch<User> broken = ObjectPatch.from(USERS.diff(a, b), (u, k) -> null, (u, c) -> null);
        assertThrows(NullPointerException.class, () -> broken.applyTo(a, ConflictPolicy.OVERWRITE));
    }
}
