package io.github.piscescup.pcommon.text.tree.render;

import io.github.piscescup.pcommon.text.table.TextTable;
import io.github.piscescup.pcommon.text.tree.TextTree;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MarkupTreeRendererTest {
    private static final TextTable MEMBERS = TextTable.builder()
        .headers("Name", "Tasks")
        .row("A&B", 2)
        .build();

    @Test
    void rendersNestedTablesBetweenTheLabelAndChildLists() {
        var tree = TextTree.builder("Department")
            .child("members", node -> node
                .table(MEMBERS)
                .child("[0].tasks", tasks -> tasks.child("Review")))
            .child("office = 上海")
            .build();

        assertEquals("""
            - Department
              - members
            
                | Name | Tasks |
                | :--- | ---: |
                | A&amp;B | 2 |
            
                - \\[0\\].tasks
                  - Review
              - office = 上海""", tree.toMarkdown());
        assertEquals("""
            <ul>
              <li>Department
                <ul>
                  <li>members
                    <table>
                      <thead>
                        <tr>
                          <th scope="col" style="text-align: left">Name</th>
                          <th scope="col" style="text-align: right">Tasks</th>
                        </tr>
                      </thead>
                      <tbody>
                        <tr>
                          <td style="text-align: left">A&amp;B</td>
                          <td style="text-align: right">2</td>
                        </tr>
                      </tbody>
                    </table>
                    <ul>
                      <li>[0].tasks
                        <ul>
                          <li>Review</li>
                        </ul>
                      </li>
                    </ul>
                  </li>
                  <li>office = 上海</li>
                </ul>
              </li>
            </ul>""", tree.toHtml());
    }

    @Test
    void escapesLabelsAndKeepsLineBreaksInsideTheirListItems() {
        var tree = TextTree.builder("<root>\r\n&")
            .child("# *heading*")
            .child("+ \\_x_|~`")
            .child("- [link](url)")
            .child("1. item")
            .child("2) item")
            .child("    leading spaces")
            .child("\tleading tab")
            .child("😀\u2028</li><script>")
            .build();
        assertEquals("""
            - &lt;root&gt;<br>&amp;
              - \\# \\*heading\\*
              - \\+ \\\\\\_x\\_\\|\\~\\`
              - \\- \\[link\\](url)
              - 1\\. item
              - 2\\) item
              - &#32;   leading spaces
              - &#9;leading tab
              - 😀<br>&lt;/li&gt;&lt;script&gt;""", tree.toMarkdown());
        String html = tree.toHtml();
        assertTrue(html.contains("<li>&lt;root&gt;<br>&amp;"));
        assertTrue(html.contains("<li>😀<br>&lt;/li&gt;&lt;script&gt;</li>"));
        assertFalse(html.contains("<script>"));
    }

    @Test
    void preservesTextBlocksAndTheirOrderAroundTables() {
        var table = TextTable.builder().headers("A|B").row("x < y").build();
        var tree = TextTree.builder("notes")
            .block("  first\r\n````\n</pre>")
            .table(table)
            .block("last\r")
            .build();
        assertEquals("""
            - notes
            
              `````
                first
              ````
              </pre>
              `````
            
              | A\\|B |
              | :--- |
              | x &lt; y |
            
              ```
              last
              ```""", tree.toMarkdown());
        assertEquals("<ul>\n  <li>notes\n    <pre>  first\n````\n&lt;/pre&gt;</pre>\n"
            + table.toHtml().indent(4) + "    <pre>last\n</pre>\n  </li>\n</ul>", tree.toHtml());
    }

    @Test
    void retainsEmptyLabelsAndBlankLinesInBlocks() {
        var tree = TextTree.builder("").block("").block("\nA\n\nB").build();
        assertEquals("- <span></span>\n\n  ```\n  ```\n\n  ```\n  \n  A\n  \n  B\n  ```",
            tree.toMarkdown());
        assertEquals("<ul>\n  <li>\n    <pre></pre>\n    <pre>\n\nA\n\nB</pre>\n  </li>\n</ul>",
            tree.toHtml());
        var blank = TextTree.builder("\n").child("visible").build();
        assertEquals("- <span><br></span>\n  - visible", blank.toMarkdown());
    }

    @Test
    void supportsAStandaloneRootAndRejectsNullInput() {
        var tree = TextTree.builder("root").build();
        var markdown = new MarkdownTreeRenderer();
        var html = new HtmlTreeRenderer();
        assertEquals("- root", tree.render(markdown));
        assertEquals("<ul>\n  <li>root</li>\n</ul>", tree.render(html));
        assertThrows(NullPointerException.class, () -> markdown.render(null));
        assertThrows(NullPointerException.class, () -> html.render(null));
    }
}
