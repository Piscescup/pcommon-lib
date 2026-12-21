package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.table.*;
import io.github.piscescup.pcommon.text.unicode.TextWidth;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlainTextTableRendererTest {
    @Test
    void alignsMixedWidthsAndNumericValuesIncludingHeaders() {
        var table = TextTable.builder().headers("Name", "ID")
            .row("张三", 1).row("👩🏽‍💻", 20).row("e\u0301", 321).build();
        assertEquals("""
            ┌──────┬─────┐
            │ Name │  ID │
            ├──────┼─────┤
            │ 张三 │   1 │
            │ 👩🏽‍💻   │  20 │
            │ é    │ 321 │
            └──────┴─────┘""", table.toPlainText());
        assertEquals(table.toPlainText(), table.toPlainText(TableStyle.SINGLE));
    }

    @Test
    void supportsAllBordersAndKeepsRenderersIndependentOfTheirBuilder() {
        var table = TextTable.builder().headers("A", "B").row("a", "b").build();
        var builder = PlainTextTableRenderer.builder().padding(0);
        var ascii = builder.style(TableStyle.ASCII).build();
        var rounded = builder.style(TableStyle.ROUNDED).build();
        assertEquals("+-+-+\n|A|B|\n+-+-+\n|a|b|\n+-+-+", table.render(ascii));
        assertEquals("╭─┬─╮\n│A│B│\n├─┼─┤\n│a│b│\n╰─┴─╯", table.render(rounded));
        assertEquals("╔═╦═╗\n║A║B║\n╠═╬═╣\n║a║b║\n╚═╩═╝",
            table.render(builder.style(TableStyle.DOUBLE).build()));
        assertEquals("A B\n─ ─\na b", table.render(builder.style(TableStyle.MINIMAL).build()));
        assertEquals("A B\na b", table.render(builder.style(TableStyle.BORDERLESS).build()));
        assertEquals("┌───┐\n│ A │\n└───┘", TextTable.builder().headers("A").build().toPlainText());
    }

    @Test
    void fitsEachPhysicalLineIndependentlyIncludingEmptyLines() {
        var table = TextTable.builder()
            .column(TableColumn.of("A\r\nB").maxWidth(3).overflow(Overflow.WRAP))
            .column(TableColumn.of("Center").maxWidth(4).align(Alignment.CENTER))
            .column(TableColumn.of("Cut").maxWidth(3).overflow(Overflow.TRUNCATE))
            .row("华x👩‍💻a\r\n\nb\n", "ab中c\nX", "a中Z\nxy")
            .build();
        assertEquals("""
            ┌─────┬──────┬─────┐
            │ A   │ Cen… │ Cut │
            │ B   │      │     │
            ├─────┼──────┼─────┤
            │ 华x │ ab…  │ a中 │
            │ 👩‍💻a │  X   │ xy  │
            │     │      │     │
            │ b   │      │     │
            │     │      │     │
            └─────┴──────┴─────┘""", table.toPlainText());
        assertEquals("ab中c\nX", table.rows().getFirst().get(1));
    }

    @Test
    void shrinksWidestColumnsWhileRespectingMinimaAndDistributingRemainders() {
        var table = TextTable.builder().column(TableColumn.of("A").minWidth(5))
            .headers("B", "C", "D").row("abcdefgh", "123456", "123456", "x").build();
        var renderer = PlainTextTableRenderer.builder().padding(0).maxWidth(18).build();
        assertEquals("""
            ┌─────┬────┬───┬─┐
            │A    │B   │C  │D│
            ├─────┼────┼───┼─┤
            │abcd…│123…│12…│x│
            └─────┴────┴───┴─┘""", table.render(renderer));
        assertTrue(table.toPlainText().contains("123456"));
        assertThrows(IllegalArgumentException.class,
            () -> table.render(PlainTextTableRenderer.builder().padding(0).maxWidth(12).build()));
    }

    @Test
    void respectsMixedMinimumWidthsEvenWhenTheMeasuredWidthIsMaxInt() {
        var table = TextTable.builder().column(TableColumn.of("A"))
            .column(TableColumn.of("B").minWidth(10))
            .row("abcd", "abcdefghijk").build();
        var renderer = PlainTextTableRenderer.builder().style(TableStyle.BORDERLESS).padding(0);
        assertThrows(IllegalArgumentException.class, () -> table.render(renderer.maxWidth(11).build()));
        for (int width : List.of(12, 13)) {
            var rendered = table.render(renderer.maxWidth(width).build());
            rendered.lines().forEach(line -> assertEquals(width, TextWidth.widthOf(line)));
        }

        int[] widths = {Integer.MAX_VALUE, Integer.MAX_VALUE};
        PlainTextTableRenderer.shrink(widths, table.columns(), 12);
        assertArrayEquals(new int[]{2, 10}, widths);
    }

    @Test
    void neverExceedsBudgetForAnyStyleOrOverflowPolicy() {
        for (var style : TableStyle.values()) {
            for (var overflow : Overflow.values()) {
                var table = TextTable.builder().column(TableColumn.of("A").overflow(overflow))
                    .column(TableColumn.of("B").overflow(overflow)).headers("C")
                    .row("🇨🇳中abcd", "👩🏽‍💻ef\nX", "e\u0301")
                    .row("ab", "👩‍💻", "中文")
                    .build();
                for (int width = 13; width <= 24; width++) {
                    var renderer = PlainTextTableRenderer.builder().style(style).maxWidth(width).build();
                    String rendered = table.render(renderer);
                    int expected = Math.min(width, TextWidth.widthOf(table.toPlainText(style).lines().findFirst().orElseThrow()));
                    for (String line : rendered.split("\n", -1)) {
                        assertEquals(expected, TextWidth.widthOf(line), rendered);
                    }
                }
            }
        }
    }

    @Test
    void keepsBordersAndPaddingAlignedAtGraphemeBoundaries() {
        for (var alignment : Alignment.values()) {
            var table = TextTable.builder()
                .column(TableColumn.of("name").align(alignment))
                .column(TableColumn.of("B").align(alignment))
                .row("🏽", "\u0D4E")
                .row("\u0D4E", "🏽")
                .row("🧑🏽", "ok").build();
            for (var style : TableStyle.values()) {
                for (int padding : List.of(0, 1)) {
                    var renderer = PlainTextTableRenderer.builder().style(style).padding(padding).build();
                    String rendered = table.render(renderer);
                    int expected = TextWidth.widthOf(rendered.lines().findFirst().orElseThrow());
                    rendered.lines().forEach(line -> assertEquals(expected, TextWidth.widthOf(line), rendered));
                }
            }
        }
    }

    @Test
    void handlesOversizeGraphemesAndControlCharactersWithoutChangingStoredText() {
        var table = TextTable.builder().column(TableColumn.of("A").maxWidth(1).overflow(Overflow.WRAP))
            .headers("B").row("中x", "\t\u001B[0m\u0007").build();
        assertEquals(List.of("中x", "\t\u001B[0m\u0007"), table.rows().getFirst());
        String result = table.toPlainText();
        assertTrue(result.contains("│ … │     �[0m� │\n│ x │"));
        assertFalse(result.contains("\u001B"));
        assertFalse(result.contains("\t"));
    }

    @Test
    void rejectsInvalidRendererSettingsAndImpossibleBudgets() {
        var builder = PlainTextTableRenderer.builder();
        assertThrows(IllegalArgumentException.class, () -> builder.padding(-1));
        assertThrows(IllegalArgumentException.class, () -> builder.maxWidth(0));
        assertThrows(NullPointerException.class, () -> builder.style(null));
        var table = TextTable.builder().headers("A").build();
        assertThrows(IllegalArgumentException.class, () -> table.render(builder.maxWidth(4).build()));
        assertThrows(IllegalArgumentException.class,
            () -> table.render(builder.maxWidth(100).padding(Integer.MAX_VALUE).build()));
    }
}
