/**
 * Bounded inspection of Java values for plain text, Markdown and HTML.
 * A {@link io.github.piscescup.pcommon.dump.Dump} is a snapshot. Its printed
 * form can combine tables and trees, while {@code toTable()} projects the
 * root onto a single table of summaries.
 *
 * <pre>{@code
 * record Member(@DumpName("Name") String name, @DumpIgnore String token, List<String> tasks) {}
 * record Department(String name, List<Member> members) {}
 *
 * var team = new Department("Software", List.of(
 *         new Member("Alice", "private", List.of("Design", "Review")),
 *         new Member("Bob", "private", List.of("Test"))));
 * var report = Dump.builder(team).limit(20).maxDepth(2).build();
 * report.print();
 * String html = report.toHtml();
 * }</pre>
 *
 * <p>Capture consumes iterators and invokes selected public accessors.
 * It does not close sources. Use {@link io.github.piscescup.pcommon.dump.DumpIgnore}
 * to suppress properties before access. Custom formatters receive whole
 * values and are responsible for the text they return.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
package io.github.piscescup.pcommon.dump;
