package io.github.piscescup.pcommon.dump;

import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TextTable;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DumpRenderingBoundaryTest {
    @Test
    void escapesTitleHeadersAndMultilineCellsInNestedTables() {
        record Row(@DumpName("<A|B>") String text) {
        }
        String text = "[x] | &\r\n<br>\u2028end";
        var dump = Dump.builder(List.of(new Row(text))).title("# <root>").build();

        String markdown = dump.toMarkdown();
        assertTrue(markdown.startsWith("- \\# &lt;root&gt; (1)"));
        assertTrue(markdown.contains("| &lt;A\\|B&gt; |"));
        assertTrue(markdown.contains("| \\[x\\] \\| &amp;<br>&lt;br&gt;<br>end |"));
        String html = dump.toHtml();
        assertTrue(html.contains("# &lt;root&gt; (1)"));
        assertTrue(html.contains("&lt;A|B&gt;"));
        assertTrue(html.contains("[x] | &amp;<br>&lt;br&gt;<br>end"));
        assertEquals(text, dump.toTable().rows().getFirst().getFirst());
    }

    @Test
    void keepsColumnsWithIdenticalDisplayNamesSeparateWhenReorderedOrExcluded() {
        record Pair(@DumpName("Value") String first, @DumpName("Value") String second) {
        }
        var builder = Dump.builder(List.of(new Pair("a", "b"), new Pair("c", "d"))).include("second", "first");
        var table = builder.build().toTable();
        assertEquals(List.of("Value", "Value"), table.columns().stream().map(TextTable.Column::header).toList());
        assertEquals(List.of(List.of("b", "a"), List.of("d", "c")), table.rows());
        assertEquals(List.of(List.of("a"), List.of("c")), builder.exclude("second").build().toTable().rows());
    }

    @Test
    void countsWholeGraphemesInFormatterResultsAndPreservesExactLengthValues() {
        String prefix = "🇨🇳👩🏾‍💻";
        String exact = prefix + "e\u0301";
        var dump = Dump.builder(new int[]{0, 1, 2}).maxStringLength(3)
            .format(int.class, n -> switch (n) {
                case 0 -> "";
                case 1 -> exact;
                default -> exact + "!";
            }).build();
        assertEquals(List.of(List.of(""), List.of(exact), List.of(prefix + "…")), dump.toTable().rows());
    }

    @Test
    void sanitizesTerminalControlsInPlainTextWithoutChangingCapturedCells() {
        String text = "\u001B[31mred\u0000\tend";
        var dump = Dump.builder(List.of(1)).format(int.class, ignored -> text).build();
        assertTrue(dump.toPlainText().contains("�[31mred�    end"));
        assertEquals(text, dump.toTable().rows().getFirst().getFirst());
    }

    @Test
    void defersBuilderChangesMadeInsideAFormatterUntilTheNextCapture() {
        var builder = Dump.builder(new int[]{1, 2});
        builder.format(Number.class, n -> {
            builder.format(int.class, i -> "new-" + i).limit(1).showTypes().title("Updated");
            return "old-" + n;
        });
        var first = builder.build();
        var second = builder.build();
        assertEquals(List.of(List.of("old-1"), List.of("old-2")), first.toTable().rows());
        assertEquals("int[] (2)", first.toTree().label());
        assertEquals(List.of(List.of("Integer", "new-1")), second.toTable().rows());
        assertEquals("Updated: int[] (1 of 2)", second.toTree().label());
    }

    @Test
    void isolatesFormatterFailuresWithoutRenderingTheExceptionOrSuppressingErrors() {
        var failure = new IllegalArgumentException() {
            @Override
            public String getMessage() {
                throw new AssertionError("read exception message");
            }

            @Override
            public String toString() {
                throw new AssertionError("formatted exception");
            }
        };
        var dump = Dump.builder(List.of(1, 2)).format(int.class, n -> {
            if (n == 1) throw failure;
            return "ok";
        }).build();
        assertTrue(dump.toHtml().contains("&lt;error: IllegalArgumentException&gt;"));
        assertTrue(dump.toMarkdown().contains("&lt;error: IllegalArgumentException&gt;"));
        assertEquals("ok", dump.toTable().rows().getLast().getLast());

        var fatal = new AssertionError();
        assertSame(fatal, assertThrows(AssertionError.class,
            () -> Dump.builder(1).format(int.class, ignored -> {
                throw fatal;
            }).build()));
    }

    @Test
    void preservesSpecialNumbersAndAlignsOnlyUnformattedNumericColumns() {
        var values = Arrays.asList(null, Double.NaN, Double.NEGATIVE_INFINITY, -0.0, Double.POSITIVE_INFINITY);
        var builder = Dump.builder(values);
        var numeric = builder.build().toTable();
        assertEquals(List.of("null", "NaN", "-Infinity", "-0.0", "Infinity"),
            numeric.rows().stream().map(List::getFirst).toList());
        assertEquals(Alignment.RIGHT, numeric.columns().getFirst().alignment());
        var formatted = builder.format(Number.class, n -> "n=" + n).build().toTable();
        assertEquals(Alignment.LEFT, formatted.columns().getFirst().alignment());
        assertEquals(List.of("null"), formatted.rows().getFirst());
    }
}
