package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.text.tree.TextTree;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class DumpTraversalBoundaryTest {
    @Test
    void stopsAnEndlessGetterChainAtTheMaximumSupportedDepth() {
        var reads = new AtomicInteger();
        class Link {
            public Link getNext() {
                assertTrue(reads.incrementAndGet() <= 129, "read beyond the depth limit");
                return new Link();
            }
        }
        var dump = Dump.builder(new Link()).maxDepth(128).build();
        // The root is at depth zero. Its 128th descendant can still read its next link.
        assertEquals(129, reads.get());
        assertTrue(dump.toPlainText().endsWith("next = <Link>"));
        assertEquals(129, reads.get());
    }

    @Test
    void reservesTheMapValueEvenWhenTheKeyIsAnEndlessIterator() {
        class Endless implements Iterator<Integer>, AutoCloseable {
            int reads;

            @Override
            public boolean hasNext() {
                assertTrue(reads < 3, "looked past the node budget");
                return true;
            }

            @Override
            public Integer next() {
                return ++reads;
            }

            @Override
            public void close() {
                fail("closed a caller-owned iterator");
            }
        }
        var key = new Endless();
        var dump = Dump.builder(Map.of(key, "reserved")).limit(Integer.MAX_VALUE).maxNodes(6).build();
        assertEquals(List.of(List.of("0", "(≥3)", "reserved")), dump.toTable().rows());
        assertTrue(dump.toPlainText().contains("… truncated"));
        assertEquals(3, key.reads);
    }

    @Test
    void distinguishesARepeatedMapKeyAndValueFromTheirOwnCyclesAndCachesFailedReads() {
        class Node {
            int reads;

            public Node getSelf() {
                return this;
            }

            public String getProblem() {
                reads++;
                throw new IllegalStateException(new IllegalArgumentException("private"));
            }
        }
        var node = new Node();
        var details = Dump.of(Map.of(node, node)).toTree().children();
        assertEquals(List.of("[0].key = Node", "[0].value = Node"),
            details.stream().map(TextTree::label).toList());
        assertTrue(details.getFirst().toPlainText().contains("self = <circular reference: $[0].key>"));
        assertTrue(details.getLast().toPlainText().contains("self = <circular reference: $[0].value>"));
        for (var branch : details) {
            assertTrue(branch.toPlainText().contains("problem = <error: IllegalStateException>"));
        }
        assertEquals(1, node.reads);
    }

    @Test
    void keepsLogicalReferencePathsAcrossRenamesOptionalsAndArrays() {
        record Root(@DumpName("Displayed") Optional<Object[]> payload) {
        }
        var array = new Object[2];
        var payload = Optional.of(array);
        array[0] = payload;
        array[1] = array;
        var dump = Dump.of(new Root(payload));
        var wrapper = dump.toTree().children().getFirst();
        assertEquals("Displayed = Optional", wrapper.label());
        var block = assertInstanceOf(TextTree.TableBlock.class, wrapper.children().getFirst().blocks().getFirst());
        assertEquals(List.of(List.of("Optional", "<circular reference: $.payload>"),
            List.of("Object[]", "<circular reference: $.payload.value>")), block.table().rows());
    }

    @Test
    void expandsAOneShotSourceAfterSeeingItFirstBeyondTheDepthLimit() {
        record Box(Iterable<String> source) {
        }
        record Pair(Box deep, Iterable<String> direct) {
        }
        var opens = new AtomicInteger();
        Iterable<String> source = () -> {
            assertEquals(1, opens.incrementAndGet());
            return List.of("visible").iterator();
        };
        var dump = Dump.builder(new Pair(new Box(source), source)).maxDepth(1).build();
        var paths = dump.toTree().children();
        assertEquals("source = <Iterable>", paths.getFirst().children().getFirst().label());
        assertEquals("direct (1)", paths.getLast().label());
        assertTrue(paths.getLast().toPlainText().contains("visible"));
        assertEquals(1, opens.get());
    }

    @Test
    void snapshotsBothSidesOfASharedEntryBeforeFormattingItsKey() {
        record Pair(Map<String, String> first, Map<String, String> second) {
        }
        var source = new LinkedHashMap<String, String>();
        source.put("key", "original");
        var dump = Dump.builder(new Pair(source, source)).format(String.class, text -> {
            if (text.equals("key")) source.put("key", "updated");
            return text;
        }).build();
        assertEquals("updated", source.get("key"));
        var branches = dump.toTree().children();
        assertEquals(2, branches.size());
        for (var branch : branches) {
            var block = assertInstanceOf(TextTree.TableBlock.class, branch.blocks().getFirst());
            assertEquals(List.of(List.of("key", "original")), block.table().rows());
        }
    }

    @Test
    void truncatesADescendingTreeRangeWithinItsBounds() {
        var tree = new TreeSet<>(List.of(0, 1, 2, 3, 4, 5));
        var range = tree.subSet(1, true, 5, false).descendingSet();
        var dump = Dump.builder(range).limit(2).build();
        assertEquals(List.of(List.of("4"), List.of("3")), dump.toTable().rows());
        assertTrue(dump.toPlainText().contains("… truncated"));
    }

    @Test
    void preservesIgnoreAcrossAGenericInterfaceDiamondAndAnAnonymousOverride() {
        interface Account<T> {
            @DumpIgnore
            T getToken();

            @DumpName("Display name")
            T getName();
        }
        interface Left extends Account<String> {
        }
        interface Right extends Account<String> {
        }
        interface View extends Left, Right {
        }
        var view = new View() {
            @Override
            @DumpName("Key")
            public String getToken() {
                throw new AssertionError("read token");
            }

            @Override
            public String getName() {
                return "Alice";
            }
        };
        var dump = Dump.builder(view).include("token", "name").showTypes().build();
        assertFalse(dump.toTree().label().isBlank());
        assertEquals(List.of(List.of("Display name", "String", "Alice")), dump.toTable().rows());
    }
}
