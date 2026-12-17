package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.text.tree.TextTree;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DumpSessionTest {
    private record Member(String name, Iterable<String> tasks) {
    }

    private record Department(String name, List<Member> members) {
    }

    @Test
    void readsASharedOneShotIterableOnceForSummariesDetailsAndAllRenderers() {
        var iterations = new AtomicInteger();
        var reads = new AtomicInteger();
        Iterable<String> tasks = () -> {
            assertEquals(1, iterations.incrementAndGet());
            return List.of("Design", "Review").stream().peek(item -> reads.incrementAndGet()).iterator();
        };
        var department = new Department("Software", List.of(new Member("Alice", tasks), new Member("Bob", tasks)));
        var dump = Dump.of(department);
        assertEquals(2, reads.get());
        TextTree members = dump.toTree().children().getLast();
        assertEquals("members (2)", members.label());
        var table = assertInstanceOf(TextTree.TableBlock.class, members.blocks().getFirst()).table();
        assertEquals(List.of(List.of("0", "Alice", "(2)"), List.of("1", "Bob", "(2)")), table.rows());
        assertEquals(List.of("[0].tasks (2)", "[1].tasks (2)"),
            members.children().stream().map(TextTree::label).toList());
        assertTrue(dump.toPlainText().contains("Design"));
        assertTrue(dump.toMarkdown().contains("Review"));
        assertEquals(3, dump.toHtml().split("<table>", -1).length - 1);
        assertEquals(1, iterations.get());
        assertEquals(2, reads.get());
    }

    private record Pair(Object first, Object second) {
    }

    @Test
    void remembersFailuresOpeningSharedSequencesAndMaps() {
        var attempts = new AtomicInteger();
        Iterable<String> broken = () -> {
            attempts.incrementAndGet();
            throw new IllegalStateException("sensitive");
        };
        var map = new AbstractMap<String, String>() {
            @Override
            public Set<Entry<String, String>> entrySet() {
                attempts.incrementAndGet();
                throw new IllegalStateException("sensitive");
            }
        };
        for (Object source : List.of(broken, map)) {
            var dump = Dump.of(new Pair(source, source));
            assertEquals(List.of(List.of("first", "<error: IllegalStateException>"),
                List.of("second", "<error: IllegalStateException>")), dump.toTable().rows());
        }
        assertEquals(2, attempts.get());
    }

    @Test
    void neverReplaysPartialRowsAfterAReadFails() {
        var calls = new AtomicInteger();
        var formats = new AtomicInteger();
        var iterator = new Iterator<String>() {
            @Override
            public boolean hasNext() {
                assertTrue(calls.get() < 2, "retried a failed iterator");
                return true;
            }

            @Override
            public String next() {
                if (calls.incrementAndGet() == 1) return "first row";
                throw new IllegalArgumentException();
            }
        };
        var dump = Dump.builder(new Pair(iterator, iterator)).format(String.class, s -> {
            formats.incrementAndGet();
            return s;
        }).build();
        assertEquals(List.of(List.of("first", "<error: IllegalArgumentException>"),
            List.of("second", "<error: IllegalArgumentException>")), dump.toTable().rows());
        assertEquals(2, calls.get());
        assertEquals(1, formats.get());
    }

    @Test
    void remembersFailuresReadingAnEntryOfASharedMap() {
        var reads = new AtomicInteger();
        var broken = new AbstractMap.SimpleImmutableEntry<>("key", "value") {
            @Override
            public String getValue() {
                reads.incrementAndGet();
                throw new IllegalStateException();
            }
        };
        var map = new AbstractMap<String, String>() {
            @Override
            public Set<Entry<String, String>> entrySet() {
                return Collections.singleton(broken);
            }
        };
        var dump = Dump.of(new Pair(map, map));
        assertEquals(List.of(List.of("first", "<error: IllegalStateException>"),
            List.of("second", "<error: IllegalStateException>")), dump.toTable().rows());
        assertEquals(1, reads.get());
    }

    @Test
    void reportsExactSizesForKnownJdkContainersEvenAtZeroLimit() {
        for (Object empty : List.of(Collections.emptyList(), Collections.emptySet(), Collections.emptyMap(),
            new EnumMap<>(Thread.State.class), EnumSet.noneOf(Thread.State.class), new IdentityHashMap<>())) {
            var dump = Dump.builder(empty).limit(0).build();
            assertEquals(0, dump.toTree().children().size());
            assertTrue(dump.toPlainText().endsWith(" (0)"));
        }
        for (Object single : List.of(Collections.singletonList(1), Collections.singleton(1),
            Collections.singletonMap(1, 2))) {
            assertTrue(Dump.builder(single).limit(0).build().toPlainText().contains("(0 of 1)"));
        }
        var map = Map.of("a", 1, "b", 2);
        for (Object container : List.of(new TreeMap<>(map), new ConcurrentHashMap<>(map),
            new TreeSet<>(map.keySet()), new CopyOnWriteArrayList<>(map.values()), new PriorityQueue<>(map.values()))) {
            assertTrue(Dump.builder(container).limit(1).build().toPlainText().contains("(1 of 2)"));
        }
    }

    @Test
    void boundsInfiniteInputsWithoutLookingAheadOrRequiringSize() {
        var reads = new AtomicInteger();
        Iterator<Integer> generator = new Iterator<>() {
            @Override
            public boolean hasNext() {
                assertTrue(reads.get() < 3, "probed the fourth element");
                return true;
            }

            @Override
            public Integer next() {
                return reads.incrementAndGet();
            }
        };
        var dump = Dump.builder(generator).limit(3).build();
        assertEquals(List.of(List.of("1"), List.of("2"), List.of("3")), dump.toTable().rows());
        assertTrue(dump.toPlainText().contains("(≥3)"));
        assertEquals(3, reads.get());

        var lazy = new AbstractCollection<String>() {
            @Override
            public Iterator<String> iterator() {
                return List.of("A", "B").iterator();
            }

            @Override
            public int size() {
                throw new AssertionError("size would consume the iterator");
            }
        };
        var wrapped = Collections.unmodifiableCollection(lazy);
        assertEquals(2, Dump.of(wrapped).toTable().rows().size());
        assertEquals(1, Dump.builder(wrapped).limit(1).build().toTable().rows().size());
        assertTrue(Dump.builder(wrapped).limit(0).build().toTable().rows().isEmpty());
    }

    @Test
    void limitsArraysNestedContainersAndBothSidesOfMaps() {
        var numbers = Dump.builder(new double[]{1.25, 2, 3}).limit(1).build();
        assertEquals(List.of(List.of("1.25")), numbers.toTable().rows());
        assertTrue(numbers.toPlainText().contains("1 of 3"));
        var map = new LinkedHashMap<Object, Object>();
        map.put(List.of(1, 2), Set.of("x"));
        map.put("more", null);
        var preview = Dump.builder(map).limit(1).build();
        assertEquals(List.of(List.of("0", "(1 of 2)", "(1)")), preview.toTable().rows());
        assertTrue(preview.toPlainText().contains("[0].key"));
        assertTrue(preview.toPlainText().contains("[0].value"));
        assertTrue(Dump.of(map).toPlainText().contains("null"));
        assertTrue(Dump.builder(List.of(List.of(1))).maxDepth(0).build().toTree().children().isEmpty());
    }

    @Test
    void avoidsAllIteratorAccessWhenLimitOrDepthForbidsIt() {
        Iterable<String> blocked = () -> {
            throw new AssertionError("unexpected iterator()");
        };
        assertTrue(Dump.builder(blocked).limit(0).build().toTable().rows().isEmpty());
        assertTrue(Dump.builder(blocked).maxNodes(1).build().toTable().rows().isEmpty());
        var department = new Department("Software", List.of(new Member("Alice", blocked)));
        var shallow = Dump.builder(department).maxDepth(0).build();
        assertTrue(shallow.toPlainText().contains("members = (1)"));
        assertFalse(shallow.toPlainText().contains("Alice"));
        var deeper = Dump.builder(department).maxDepth(1).build();
        assertTrue(deeper.toPlainText().contains("Alice"));
        assertTrue(deeper.toPlainText().contains("<Iterable>"));
    }

    @Test
    void recognizesObjectArrayListAndMapCyclesByIdentityAndPath() {
        class Link {
            public Link next;

            @Override
            public int hashCode() {
                throw new AssertionError("no hashing");
            }

            @Override
            public boolean equals(Object other) {
                throw new AssertionError("no equality");
            }
        }
        var first = new Link();
        first.next = new Link();
        first.next.next = first;
        assertTrue(Dump.of(first).toPlainText().contains("<circular reference: $>"));
        var list = new ArrayList<>();
        list.add(list);
        assertEquals("<circular reference: $>", Dump.of(list).toTable().rows().getFirst().getFirst());
        Object[] array = new Object[1];
        array[0] = array;
        assertTrue(Dump.of(array).toPlainText().contains("<circular reference: $>"));
        var map = new LinkedHashMap<String, Object>();
        map.put("itself", map);
        assertTrue(Dump.of(List.of(map)).toPlainText().contains("<circular reference: $[0]>"));
    }

    @Test
    void reusesGetterValuesButExpandsSharedObjectsAtBothPaths() {
        class Shared {
            int calls;

            public Object getValue() {
                calls++;
                return null;
            }

            public Shared getParent() {
                return this;
            }
        }
        record Pair(Shared left, Shared right) {
        }
        var shared = new Shared();
        var dump = Dump.of(new Pair(shared, shared));
        String text = dump.toPlainText();
        assertTrue(text.contains("<circular reference: $.left>"));
        assertTrue(text.contains("<circular reference: $.right>"));
        assertEquals(2, text.split("value = null", -1).length - 1);
        assertEquals(1, shared.calls);
    }

    @Test
    void includesOnlyAffectTopLevelColumnsAndExclusionsApplyThroughout() {
        record Place(String city, String secret) {
        }
        record Person(String name, Place place) {
        }
        var people = List.of(new Person("Alice", new Place("Shanghai", "private")));
        var dump = Dump.builder(people).include("place").exclude("secret").build();
        assertTrue(dump.toPlainText().contains("city = Shanghai"));
        assertFalse(dump.toPlainText().contains("private"));
        assertFalse(dump.toPlainText().contains("Alice"));
    }

    @Test
    void reservesMapValuesAndStopsBeforeInvokingGettersPastTheGlobalBudget() {
        class Budget {
            public int getA() {
                return 1;
            }

            public int getB() {
                throw new AssertionError("over budget");
            }
        }
        var object = Dump.builder(new Budget()).maxNodes(2).build();
        assertTrue(object.toPlainText().contains("<node limit>"));
        var data = Map.of(List.of(1, 2), 42);
        var limited = Dump.builder(data).maxNodes(3).build();
        assertTrue(limited.toPlainText().contains("42"));
        assertTrue(limited.toPlainText().contains("0 of 2"));
        assertTrue(Dump.builder(data).maxNodes(2).build().toTable().rows().isEmpty());
        assertEquals(1, Dump.builder(new long[]{2, 3}).maxNodes(2).build().toTable().rows().size());
    }
}
