package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.tree.TextTree;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class DumpTest {
    private record Account(@DumpName("Display name") String name, int age, @DumpIgnore String password) {
        @Override
        public String password() {
            throw new AssertionError("sensitive data");
        }

        public String format() {
            throw new AssertionError("ordinary method");
        }
    }

    private static List<String> headers(TextTable table) {
        return table.columns().stream().map(TextTable.Column::header).toList();
    }

    @Test
    void snapshotsRecordsAndAllowsDirectTableAndTreeReuse() {
        var users = new ArrayList<>(List.of(new Account("Alice", 25, "secret"), new Account("Bob", 9, null)));
        var builder = Dump.builder(users).include("age", "password", "name", "age").include("absent");
        var dump = builder.build();
        assertEquals(List.of("age", "Display name"), headers(dump.toTable()));
        assertEquals(Alignment.RIGHT, dump.toTable().columns().getFirst().alignment());
        assertEquals(List.of(List.of("25", "Alice"), List.of("9", "Bob")), dump.toTable().rows());
        users.clear();
        builder.title("Changed").exclude("age").showTypes();
        assertEquals(dump.toTable().toPlainText(), dump.toPlainText());
        assertEquals(dump.toTable().toMarkdown(), dump.toMarkdown());
        assertEquals(dump.toTable().toHtml(), dump.toHtml());
        assertEquals("List (2)", dump.toTree().label());
        assertInstanceOf(TextTree.TableBlock.class, dump.toTree().blocks().getFirst());
        assertTrue(builder.build().toTable().rows().isEmpty());
        assertFalse(dump.toHtml().contains("secret"));
    }

    @Test
    void appliesFiltersBeforeReadingAndKeepsOrdinaryPublicFields() {
        class Contact {
            public String phone = "123";
            private int calls;

            public String getCity() {
                calls++;
                return "Shanghai";
            }

            public int getAge() {
                throw new AssertionError("excluded");
            }

            public String getSecret() {
                throw new AssertionError("not selected");
            }
        }
        var contact = new Contact();
        var builder = Dump.builder(contact).include("city", "phone", "age").exclude("age")
            .title("Selected").showTypes();
        assertEquals(0, contact.calls);
        var dump = builder.build();
        contact.phone = "456";
        assertEquals(List.of("Property", "Type", "Value"), headers(dump.toTable()));
        assertEquals(List.of(List.of("city", "String", "Shanghai"), List.of("phone", "String", "123")),
            dump.toTable().rows());
        assertEquals("Selected: Contact\n├── city: String = Shanghai\n└── phone: String = 123", dump.toPlainText());
        assertTrue(dump.toMarkdown().contains("Selected"));
        assertTrue(dump.toHtml().contains("phone: String = 123"));
        assertEquals(1, contact.calls);
        assertEquals("456", builder.build().toTable().rows().getLast().getLast());
        assertEquals(2, contact.calls);
    }

    @Test
    void formatsNestedValuesDuringCaptureAndEscapesTheirTextWhenRendering() {
        record Event(String name, LocalDate day) {
        }
        var calls = new AtomicInteger();
        var day = LocalDate.of(2026, 12, 17);
        var dump = Dump.builder(List.of(new Event("A | B", day)))
            .format(LocalDate.class, date -> {
                calls.incrementAndGet();
                return "<" + date.getDayOfMonth() + ">";
            }).build();
        assertEquals(1, calls.get());
        assertTrue(dump.toPlainText().contains("<17>"));
        assertTrue(dump.toHtml().contains("&lt;17&gt;"));
        assertTrue(dump.toMarkdown().contains("A \\| B"));
        assertEquals("<17>", dump.toTable().rows().getFirst().getLast());
        assertEquals(1, calls.get());
        assertEquals("2026-12-17", Dump.of(day).toPlainText());
    }

    @Test
    void exactFormattersWinAndRegistrationsDoNotEscapeTheirBuilder() {
        var builder = Dump.builder(42).format(Object.class, ignored -> "object")
            .format(Number.class, ignored -> "number");
        assertEquals("object", builder.build().toPlainText());
        var first = builder.format(int.class, i -> "value-" + i).build();
        assertEquals("value-42", first.toPlainText());
        assertEquals("next", builder.format(Integer.class, i -> "next").build().toPlainText());
        assertEquals("value-42", first.toPlainText());
        assertEquals("42", Dump.of(42).toPlainText());
        assertEquals("null", Dump.builder(42).format(Number.class, n -> null).build().toPlainText());
    }

    private enum Op {
        PLUS {
            @Override
            public String toString() {
                return "+";
            }
        },
        MINUS
    }

    @Test
    void usesTheDeclaringEnumForConstantsWithClassBodies() {
        assertEquals("Op = PLUS", Dump.builder(Op.PLUS).showTypes().build().toPlainText());
        var operations = Dump.of(List.of(Op.PLUS, Op.MINUS)).toTable();
        assertEquals(List.of("Value"), headers(operations));
        assertEquals(List.of(List.of("PLUS"), List.of("MINUS")), operations.rows());
    }

    @Test
    void usesContainerNamesEvenForFormattedValuesWithoutChangingFormatterSelection() {
        assertEquals("List = len=1", Dump.builder(List.of(1)).showTypes()
            .format(List.class, list -> "len=" + list.size()).build().toPlainText());
        assertEquals("Set = set", Dump.builder(Set.of(1)).showTypes()
            .format(Set.class, set -> "set").build().toPlainText());
        assertEquals("Map = map", Dump.builder(Map.of(1, 2)).showTypes()
            .format(Map.class, map -> "map").build().toPlainText());
        // An array keeps the outer container out of the List formatter.
        var lists = new Object[]{List.of(1), List.of(1, 2, 3), new ArrayList<>()};
        var table = Dump.builder(lists).format(List.class, list -> "len=" + list.size())
            .format(ArrayList.class, list -> "array list").build().toTable();
        assertEquals(List.of("Value"), headers(table));
        assertEquals(List.of(List.of("len=1"), List.of("len=3"), List.of("array list")), table.rows());
        var path = Path.of("parent", "child");
        assertEquals(path.getClass().getSimpleName() + " = " + path,
            Dump.builder(path).showTypes().build().toPlainText());
    }

    @Test
    void handlesScalarArraysAndNullsWithoutSplittingUnicodeClusters() {
        assertEquals("null", Dump.of(null).toPlainText());
        assertEquals("👩‍💻é…", Dump.builder("👩‍💻é中文").maxStringLength(3).build().toPlainText());
        assertEquals("👩‍💻", Dump.builder("👩‍💻").maxStringLength(1).build().toPlainText());
        assertEquals("…", Dump.builder("abc").maxStringLength(1).build().toPlainText());
        assertEquals(List.of(List.of("7"), List.of("42")), Dump.of(new int[]{7, 42}).toTable().rows());
        assertEquals(List.of(List.of("x"), List.of("null")), Dump.of(new String[]{"x", null}).toTable().rows());
        assertEquals(List.of(List.of("1", "one")), Dump.of(Map.of(1, "one")).toTable().rows());
        assertEquals(List.of("Type", "Value"), headers(Dump.of(Arrays.asList("x", true, null)).toTable()));
        assertTrue(Dump.of(List.of()).toTable().rows().isEmpty());
        assertTrue(Dump.of(Map.of()).toTable().rows().isEmpty());
        assertEquals("List (0)", Dump.of(List.of()).toPlainText());
        assertEquals("Map (0)", Dump.of(Map.of()).toPlainText());
    }

    @Test
    void treatsCommonJdkValuesAsScalarsBeforeInspectingTheirPropertiesOrIterators() throws IOException {
        URI uri = URI.create("https://example.org/items");
        for (Object value : List.of('A', true, new StringBuilder("copied"), LocalDate.of(2026, 12, 17),
            Duration.ofSeconds(9), new Date(0), ZoneId.of("UTC"), new UUID(0, 0), uri, uri.toURL(),
            new File("data"), Path.of("parent", "child"), Locale.US, Currency.getInstance("USD"),
            Pattern.compile("hello.*"))) {
            assertEquals(value.toString(), Dump.of(value).toPlainText());
        }
        assertEquals("java.lang.String[]", Dump.of(String[].class).toPlainText());
        assertEquals("RIGHT", Dump.of(Alignment.RIGHT).toPlainText());
    }

    @Test
    void displaysOptionalContentsAndEmptyMarkersWithoutReflectiveGetters() {
        var values = List.of(Optional.of("Alice"), OptionalInt.of(1), OptionalLong.of(2), OptionalDouble.of(3.5));
        assertEquals(List.of(List.of("Optional", "Alice"), List.of("OptionalInt", "1"),
            List.of("OptionalLong", "2"), List.of("OptionalDouble", "3.5")), Dump.of(values).toTable().rows());
        for (Object empty : List.of(Optional.empty(), OptionalInt.empty(), OptionalLong.empty(), OptionalDouble.empty())) {
            assertEquals("<empty>", Dump.of(empty).toPlainText());
        }
        assertEquals("Al…", Dump.builder(Optional.of("Alice")).maxStringLength(3).build().toPlainText());
        assertEquals("custom", Dump.builder(Optional.of("Alice"))
            .format(Optional.class, ignored -> "custom").build().toPlainText());
    }

    @Test
    void inspectsOptionalObjectsWithTheSameExclusionsAndLimitsAsNestedProperties() {
        var account = Optional.of(new Account("Alice", 25, "secret"));
        var dump = Dump.builder(account).exclude("age").build();
        assertTrue(dump.toPlainText().contains("Display name = Alice"));
        assertFalse(dump.toPlainText().contains("age"));
        assertFalse(dump.toPlainText().contains("secret"));
        assertEquals("<node limit>", Dump.builder(account).maxNodes(1).build().toPlainText());
        assertEquals("<Account>", Dump.builder(account).maxDepth(0).build().toPlainText());
    }

    @Test
    void isolatesGetterAndFormatterExceptionsWithoutReadingThrowableMessages() {
        class Faulty {
            public int getA() throws IOException {
                throw new IOException("sensitive");
            }

            public int getB() {
                throw new IllegalArgumentException() {
                    @Override
                    public String getMessage() {
                        throw new AssertionError("message accessed");
                    }
                };
            }

            public String getC() {
                return "kept";
            }
        }
        var failed = Dump.of(new Faulty());
        assertTrue(failed.toPlainText().contains("<error: IOException>"));
        assertTrue(failed.toPlainText().contains("<error: IllegalArgumentException>"));
        assertFalse(failed.toHtml().contains("sensitive"));
        assertTrue(failed.toPlainText().contains("c = kept"));
        var formatted = Dump.builder(List.of(1, 2)).format(Integer.class, n -> {
            if (n == 1) throw new ArithmeticException();
            return "success";
        }).build();
        assertTrue(formatted.toPlainText().contains("<error: ArithmeticException>"));
        assertTrue(formatted.toPlainText().contains("success"));
    }

    @Test
    void optionalFormatFailuresKeepThePayloadType() {
        record Payload(int id) {}
        var dump = Dump.builder(Optional.of(new Payload(1))).showTypes().format(Payload.class, _ -> {
            throw new IllegalStateException();
        }).build();
        assertEquals("value: Payload = <error: IllegalStateException>", dump.toTree().children().getFirst().label());
    }

    @Test
    void userExceptionsWithCheckedCausesKeepTheirOwnTypeAndDoNotInterrupt() {
        class Example {
            public int getCode() {
                throw new IllegalStateException(new IOException());
            }
        }
        assertTrue(Dump.of(new Example()).toPlainText().contains("code = <error: IllegalStateException>"));
        Iterable<String> values = () -> { throw new IllegalStateException(new IOException()); };
        assertEquals("<error: IllegalStateException>", Dump.of(values).toPlainText());
        try {
            var formatted = Dump.builder(1).format(Integer.class, _ -> {
                throw new IllegalStateException(new InterruptedException());
            }).build();
            assertEquals("<error: IllegalStateException>", formatted.toPlainText());
            assertFalse(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void arraysOfAnonymousTypesIncludeTheElementNameAndEveryDimension() {
        var element = new Object() {}.getClass();
        var array = java.lang.reflect.Array.newInstance(element, 0, 0);
        assertEquals(element.getTypeName() + "[][] (0)", Dump.of(array).toTree().label());
    }

    @Test
    void neverHidesFatalErrorsOrInterruptedAccessors() {
        class Failing {
            public int getError() {
                throw new AssertionError("fatal");
            }

            public int getInterrupt() throws InterruptedException {
                throw new InterruptedException("stop");
            }
        }
        assertThrows(AssertionError.class, () -> Dump.builder(new Failing()).include("error").build());
        try {
            var failure = assertThrows(IllegalStateException.class,
                () -> Dump.builder(new Failing()).include("interrupt").build());
            assertInstanceOf(InterruptedException.class, failure.getCause());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    @ResourceLock(Resources.SYSTEM_OUT)
    void printsToTheSelectedStreamAndDoesNotCloseIt() {
        var bytes = new ByteArrayOutputStream();
        var original = System.out;
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            Dump.print(null);
            Dump.of("你好").printTo(output);
            output.print("done");
        } finally {
            System.setOut(original);
        }
        assertEquals(String.join(System.lineSeparator(), "null", "你好", "done"), bytes.toString(StandardCharsets.UTF_8));
        assertThrows(NullPointerException.class, () -> Dump.of(null).printTo(null));
    }

    @Test
    void rejectsInvalidConfigurationBeforeInspection() {
        var builder = Dump.builder(new Account("A", 2, "ignored"));
        assertThrows(NullPointerException.class, () -> builder.title(null));
        assertThrows(IllegalArgumentException.class, () -> builder.title(" "));
        assertThrows(IllegalArgumentException.class, () -> builder.limit(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.maxDepth(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.maxDepth(129));
        assertThrows(IllegalArgumentException.class, () -> builder.maxNodes(0));
        assertThrows(IllegalArgumentException.class, () -> builder.maxStringLength(0));
        assertThrows(NullPointerException.class, () -> builder.include((String[]) null));
        assertThrows(NullPointerException.class, () -> builder.exclude("name", null));
        assertThrows(IllegalArgumentException.class, () -> builder.include("age", ""));
        assertThrows(NullPointerException.class, () -> builder.format(null, Object::toString));
        assertThrows(NullPointerException.class, () -> builder.format(String.class, null));
        assertEquals(2, builder.build().toTable().rows().size());
    }
}
