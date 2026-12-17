package io.github.piscescup.pcommon.text.table.render;

import io.github.piscescup.pcommon.text.table.Alignment;
import io.github.piscescup.pcommon.text.table.TableColumn;
import io.github.piscescup.pcommon.text.table.TextTable;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MarkupTableRendererTest {
    @Test
    void alignsHeadersAndValuesAndKeepsTextBeyondConsoleLimits() {
        record User(String name, String team, String score) {
        }
        var table = TextTable.from(List.of(new User("华 👩‍💻", "Platform", "12345")))
            .column(TableColumn.of("Name", User::name).align(Alignment.LEFT))
            .column(TableColumn.of("Team", User::team).align(Alignment.CENTER).maxWidth(3))
            .column(TableColumn.of("Score", User::score).align(Alignment.RIGHT))
            .build();

        assertEquals("""
            | Name | Team | Score |
            | :--- | :---: | ---: |
            | 华 👩‍💻 | Platform | 12345 |""", table.toMarkdown());
        assertEquals("""
            <table>
              <thead>
                <tr>
                  <th scope="col" style="text-align: left">Name</th>
                  <th scope="col" style="text-align: center">Team</th>
                  <th scope="col" style="text-align: right">Score</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td style="text-align: left">华 👩‍💻</td>
                  <td style="text-align: center">Platform</td>
                  <td style="text-align: right">12345</td>
                </tr>
              </tbody>
            </table>""", table.toHtml());
    }

    @Test
    void escapesMarkdownDelimitersOnceEvenAfterABackslash() {
        var table = TextTable.builder().headers("Head|er", "a_b")
            .row("C:\\tmp\\|a", "*bold* _em_ ~~strike~~ `code` [link](x)")
            .row("", "<br> &amp;")
            .build();

        assertEquals("""
            | Head\\|er | a\\_b |
            | :--- | :--- |
            | C:\\\\tmp\\\\\\|a | \\*bold\\* \\_em\\_ \\~\\~strike\\~\\~ \\`code\\` \\[link\\](x) |
            |  | &lt;br&gt; &amp;amp; |""", table.toMarkdown());
    }

    @Test
    void preservesLineBreaksAndEscapesUserSuppliedTagsInBothFormats() {
        var table = TextTable.builder().headers("<Header>\r\n&")
            .row("\nA\rB\r\nC\n\nD\u2028E\u2029F\n")
            .row("</td><script>alert('x')</script>")
            .build();
        String header = "&lt;Header&gt;<br>&amp;";
        String lines = "<br>A<br>B<br>C<br><br>D<br>E<br>F<br>";
        String literal = "&lt;/td&gt;&lt;script&gt;alert('x')&lt;/script&gt;";
        assertEquals("| " + header + " |\n| :--- |\n| " + lines + " |\n| " + literal + " |", table.toMarkdown());
        String html = table.toHtml();
        assertTrue(html.contains(">" + header + "</th>"));
        assertTrue(html.contains(">" + lines + "</td>"));
        assertTrue(html.contains(">" + literal + "</td>"));
        assertFalse(html.contains("<script>"));
    }

    @Test
    void supportsEmptyBodiesAndRejectsNullTables() {
        var table = TextTable.builder().headers("A").build();
        var markdown = new MarkdownTableRenderer();
        var html = new HtmlTableRenderer();
        assertEquals("| A |\n| :--- |", markdown.render(table));
        assertTrue(html.render(table).endsWith("  <tbody>\n  </tbody>\n</table>"));
        assertThrows(NullPointerException.class, () -> markdown.render(null));
        assertThrows(NullPointerException.class, () -> html.render(null));
    }
}
