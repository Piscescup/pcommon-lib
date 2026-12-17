# pcommon-diff

Compare two states in Java 25 and inspect what was created, modified or deleted. The first argument is always the
baseline.

| Input                   | Method                                          | What counts as a modification                             |
|-------------------------|-------------------------------------------------|-----------------------------------------------------------|
| Maps                    | `MapDiff.between(before, after)`                | A shared key maps to a different value                    |
| Records with unique IDs | `CollectionDiff.byKey(before, after, User::id)` | An item with the same ID has changed                      |
| Repeated elements       | `CollectionDiff.byCount(before, after)`         | An element is present on both sides with different counts |
| Sets                    | `SetDiff.between(before, after)`                | Membership changes only produce additions or removals     |
| Two objects             | `differ.diff(before, after)`                    | A registered field's comparison reports different values  |
| Captured states         | `before.diff(after)`                            | A shared identifier has a different captured value        |

## Installation

After installing the [parent project](../README.md#installation) locally, choose the individual module or the
`pcommon-lib` aggregate.

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-diff</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

```kotlin
implementation("io.github.piscescup:pcommon-diff:1.0.0-SNAPSHOT")
```

This module depends on [pcommon-contract](../pcommon-contract/README.md)
and [pcommon-collection](../pcommon-collection/README.md), which brings in `pcommon-lang`. It has no third-party runtime
dependencies. File snapshots and watching are available independently in [pcommon-io](../pcommon-io/README.md).

## Compare records by ID

```java
import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.diff.CollectionDiff;
import io.github.piscescup.pcommon.diff.DetailedDifference;
import java.util.List;

record User(long id, String name, int version) {}
var before = List.of(new User(1, "Bob", 1), new User(2, "Tom", 1), new User(4, "Jo", 1));
var after = List.of(new User(4, "Jo", 2), new User(1, "Alice", 2), new User(3, "Sam", 1));

DetailedDifference<Long, User> diff = CollectionDiff.byKey(
        before, after, User::id, (a, b) -> a.name().equals(b.name()));

diff.created().items();                // [User[id=3, name=Sam, version=1]]
diff.modified().afterItems();          // [User[id=1, name=Alice, version=2]]
diff.deleted().identifiers();          // [2]
diff.size();                           // 3L
Difference<Long> ids = diff.identifiers();
ids.modified();                        // [1]

var edit = diff.modified().find(1L).orElseThrow();
edit.before().name();                  // "Bob"
edit.after().name();                   // "Alice"

for (var change : diff.modified()) {
    System.out.println(change.identifier() + " " + change.before() + " -> " + change.after());
}
```

The ID matches the records. The predicate decides whether a pair is equivalent. Here a version change alone is ignored.
Omit the predicate to compare all record components using `Objects.equals`. A changed ID counts as a deletion and a
creation.

### Read a group

`DetailedDifference<I, T>` extends `Difference<Change<I, T>>`. Each group is a read-only collection of individual
changes. Calling `contains(change)` checks the whole record. Calling `containsIdentifier(id)` checks just its ID. The
result of `find(id)` contains a change even when the associated item is null.

| Group        | Individual record                         | Item views                      | Indexed views               |
|--------------|-------------------------------------------|---------------------------------|-----------------------------|
| `created()`  | `Creation(identifier, item)`              | `items()`                       | `asMap()`                   |
| `modified()` | `Modification(identifier, before, after)` | `beforeItems()`, `afterItems()` | `beforeMap()`, `afterMap()` |
| `deleted()`  | `Deletion(identifier, item)`              | `items()`                       | `asMap()`                   |

## Compare maps, counts and sets

```java
import io.github.piscescup.pcommon.diff.CollectionDiff;
import io.github.piscescup.pcommon.diff.MapDiff;
import io.github.piscescup.pcommon.diff.SetDiff;
import java.util.List;
import java.util.Map;
import java.util.Set;

var config = MapDiff.between(Map.of("port", 8080), Map.of("port", 9090));
config.modified().beforeMap();         // {port=8080}
config.modified().afterMap();          // {port=9090}

var counts = CollectionDiff.byCount(List.of("a", "a", "b"), List.of("a", "c"));
counts.modified().find("a").orElseThrow().before(); // 2L
counts.created().asMap();              // {c=1}
counts.deleted().asMap();              // {b=1}

var tags = SetDiff.between(Set.of("java", "old"), Set.of("java", "new"));
tags.created();                        // [new]
tags.modified();                       // []
tags.deleted();                        // [old]
```

## Capture mutable state

Use `MapSnapshot.capture(map)` or `CollectionSnapshot.capture(items, identifier)` when the same container will be
updated in place. Both implement `Diffable` and expose a read-only index through `entries()`. By default the captured
values are shared. Pass a copier to preserve the old state of mutable items. The copier may also project values into a
different type.

```java
import io.github.piscescup.pcommon.diff.MapSnapshot;
import java.util.Map;

var name = new StringBuilder("Bob");
var live = Map.of(1L, name);
var before = MapSnapshot.capture(live, StringBuilder::toString);
name.append(" Smith");
var after = MapSnapshot.capture(live, StringBuilder::toString);

var edit = before.diff(after).modified().find(1L).orElseThrow();
edit.before(); // "Bob"
edit.after();  // "Bob Smith"
```

`CollectionSnapshot.capture(items, identifier, copier)` reads each item's identifier before copying that item. A
snapshot stores the extracted identifiers, so they must keep stable equality and hash codes. Both snapshot types accept
a comparison predicate in `before.diff(after, sameItem)`.

## Audit fields and select changes

Register typed extractors on an `ObjectDiffer`. Each field can have its own comparison rule. Reuse `differ::equivalent`
with maps, keyed collections or snapshots to decide which items to report.

```java
import io.github.piscescup.pcommon.diff.CollectionSnapshot;
import io.github.piscescup.pcommon.diff.ObjectDiffer;
import java.util.List;

record User(long id, String name, String email) {}
var differ = ObjectDiffer.<User>builder()
        .field("name", User::name)
        .field("email", User::email, String::equalsIgnoreCase)
        .build();
var before = CollectionSnapshot.capture(List.of(new User(1, "Bob", "b@example.com")), User::id);
var after = CollectionSnapshot.capture(List.of(
        new User(1, "Alice", "B@example.com"), new User(2, "Sam", "s@example.com")), User::id);

var diff = before.diff(after, differ::equivalent);
var edit = diff.modified().find(1L).orElseThrow();
var fields = differ.diff(edit.before(), edit.after());
fields.modifiedFields();                // [name]
fields.unchangedFields();               // [email]
fields.find("name").orElseThrow().before(); // "Bob"

var selected = diff.filterIdentifiers(id -> id == 1L);
var updated = selected.toPatch().applyTo(before.entries());
updated.get(1L).email();                // "B@example.com"
updated.containsKey(2L);                // false
```

- `ObjectDiffer` requires at least one named field and two non-null objects. Field names are unique, non-blank and
  case-sensitive. The default predicate uses `Objects.equals`. Custom predicates receive any null field values directly.
- `equivalent` stops at the first difference. `diff` visits every registered field in order. `ObjectDiff.find(name)`
  returns a `FieldChange<?>` inside an optional for a changed field. Unknown and unchanged names yield an empty
  optional.
- Field rules determine **which records** are selected. The patch writes each selected record in full, including the
  email spelling in the example.
- Use `diff.filter(change -> ...)` for individual change records or `diff.filterIdentifiers(id -> ...)` for their
  identifiers. Both visit creations, modifications and deletions in order. On a group,
  `diff.modified().filter(m -> m.after().name().startsWith("A")).afterItems()` keeps the typed item views.
- `reverse()` exchanges creations with deletions and swaps the two sides of a modification. Reversing a difference, a
  group or an individual change preserves the recorded order without invoking comparison logic again. `SetDiff` supports
  membership filtering and reversal. `ObjectDiff` and `FieldChange` also support reversal.

## Apply a patch and handle conflicts

```java
import io.github.piscescup.pcommon.diff.MapDiff;
import io.github.piscescup.pcommon.diff.patch.ConflictPolicy;
import java.util.Map;

var before = Map.of("port", 8080, "workers", 2);
var after = Map.of("port", 9090, "workers", 4);
var patch = MapDiff.between(before, after).toPatch();
var updated = patch.applyTo(before);
var restored = patch.reverse().applyTo(updated);
restored.equals(before);                 // true

var live = Map.of("port", 8888, "workers", 2);
patch.canApplyTo(live);                  // false
var conflict = patch.conflicts(live).getFirst();
conflict.identifier();                   // "port"
conflict.expectedValue();                // 8080
conflict.actualValue();                  // 8888
var partial = patch.applyTo(live, ConflictPolicy.SKIP);
partial.get("port");                     // 8888
partial.get("workers");                  // 4
```

A creation requires an absent key. Edits and deletions require a present key and the exact original value under
`Objects.equals`, even when the difference used a custom predicate. Check `expectedPresent()` and `actualPresent()` to
distinguish missing entries from null values. Unrecorded keys are left alone.

`MapPatch.from(difference)` takes a shallow snapshot of the three groups, including those supplied by custom
`DetailedDifference` implementations. Each change must be non-null. An identifier, including `null`, can occur only once
across all groups. Invalid input fails when the patch is created.

| Policy           | If a conflict occurs                                                           |
|------------------|--------------------------------------------------------------------------------|
| `FAIL` (default) | Throw `PatchConflictException` with every conflict available via `conflicts()` |
| `SKIP`           | Keep conflicting entries as they are and apply the remaining changes           |
| `OVERWRITE`      | Apply additions, replacements and removals without comparing the old values    |

Applying a patch returns a new read-only map. Surviving keys keep target order, and new keys are appended. A strict
forward and reverse application restores the mappings but may change iteration order. The inverse covers every recorded
change, including any that were skipped. To undo a particular application with conflicts, keep the original target and
use `MapDiff.between(partial, live).toPatch()`.

## Comparison rules

- Comparison results are unmodifiable shallow snapshots. Changes to the source containers do not affect the results. Use
  immutable items or copy values at capture time to preserve historical fields.
- Creations and modifications follow the new input order. Deletions follow the original order. Both views of modified
  items share the same identifier order. Moving an item alone has no effect.
- Keys use `LinkedHashMap` equality. Map and keyed comparisons reject duplicate identifiers on either side with
  `IllegalArgumentException`, including duplicate null identifiers. For repeated elements use `byCount`.
- A missing key differs from a key mapped to null. Null elements, identifiers and items are supported when the supplied
  functions handle them. A custom predicate receives the old and new items once per matched identifier.
- `size()` counts changes. For `byCount`, changing an element's count from 8 to 2 is one modification. For a simple set
  difference, `created()` and `deleted()` return sets of elements directly.
