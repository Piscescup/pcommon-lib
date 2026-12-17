package io.github.piscescup.pcommon;

import io.github.piscescup.pcommon.collect.ListUtils;
import io.github.piscescup.pcommon.config.Config;
import io.github.piscescup.pcommon.config.ConfigDefinition;
import io.github.piscescup.pcommon.config.ConfigEntry;
import io.github.piscescup.pcommon.config.ConfigOrigin;
import io.github.piscescup.pcommon.config.ConfigProperty;
import io.github.piscescup.pcommon.config.ConfigResolution;
import io.github.piscescup.pcommon.config.source.MapConfigSource;
import io.github.piscescup.pcommon.contract.Builder;
import io.github.piscescup.pcommon.contract.Snapshotable;
import io.github.piscescup.pcommon.contract.StatisticsProvider;
import io.github.piscescup.pcommon.contract.diff.Difference;
import io.github.piscescup.pcommon.diff.CollectionDiff;
import io.github.piscescup.pcommon.diff.CollectionSnapshot;
import io.github.piscescup.pcommon.diff.ObjectDiffer;
import io.github.piscescup.pcommon.diff.patch.PatchConflictException;
import io.github.piscescup.pcommon.function.failable.FailableFunction;
import io.github.piscescup.pcommon.io.FileUtils;
import io.github.piscescup.pcommon.io.file.FileInfo;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.file.FileStatistics;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.io.sync.DirectoryComparison;
import io.github.piscescup.pcommon.io.sync.DirectorySynchronizer;
import io.github.piscescup.pcommon.io.sync.SyncOptions;
import io.github.piscescup.pcommon.io.watch.DirectorySnapshot;
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.stream.MoreGatherers;
import io.github.piscescup.pcommon.text.match.WildcardMatcher;
import io.github.piscescup.pcommon.text.split.Splitter;
import io.github.piscescup.pcommon.text.unicode.UnicodeUtils;
import io.github.piscescup.pcommon.time.range.DateTimeRanges;
import io.github.piscescup.pcommon.util.result.Try;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Executable examples for the README, compiled against the aggregate dependency.
 */
class ModuleExamplesTest {
    @Test
    void loadConfigurationFromSeveralSources(@TempDir Path directory) throws IOException {
        String key = "server.port";
        Path file = Files.writeString(directory.resolve("application.properties"), "server.port=8082\n");
        var config = Config.builder()
            .defaults(Map.of(key, "8080"))
            .classpath("application.properties")
            .properties(file)
            .environment(Map.of("SERVER_PORT", key))
            .systemProperties(Set.of(key))
            .build();
        var port = config.trace(key);
        var expected = new ArrayList<>(List.of("8080", "8081", "8082"));
        String environment = System.getenv("SERVER_PORT");
        if (environment != null) {
            expected.add(environment);
            assertEquals("SERVER_PORT", port.entries().get(3).origin().originalKey());
        }
        String jvm = System.getProperty(key);
        if (jvm != null) expected.add(jvm);
        assertEquals(expected, port.entries().stream().map(ConfigEntry::value).toList());
        assertEquals(expected.getLast(), port.value());
        assertEquals(expected.getLast(), config.get(ConfigDefinition.string(key)));
        assertEquals(expected.size() - 1, port.overrideCount());
    }

    @Test
    void readAndDiagnoseATypedConfigurationKey() throws IOException {
        var port = ConfigDefinition.integer("server.port")
            .withDefault(8080)
            .validate(p -> p >= 1 && p <= 65535, "expected a port in 1..65535");
        var builder = Config.builder().map("local", Map.of(port.key(), "9090"));
        var config = builder.build();
        assertEquals(9090, config.get(port));
        assertEquals("local", config.trace(port.key()).origin().sourceName());

        var invalid = builder.map("deployment", Map.of(port.key(), "70000")).build();
        var result = invalid.resolve(port);
        String summary = switch (result) {
            case ConfigResolution.Success<Integer> success -> success.origin().sourceName();
            case ConfigResolution.Missing<Integer> missing -> missing.key();
            case ConfigResolution.Failure<Integer> failure -> failure.stage() + " in " + failure.origin().sourceName();
        };
        assertEquals("VALIDATION in deployment", summary);
        assertEquals("9090", invalid.trace(port.key()).overridden().getFirst().value());
        assertEquals(8080, Config.builder().build().get(port));
    }

    @Test
    void distinguishMappedKeysFromDefinitionDefaults() {
        var defaults = new MapConfigSource("Defaults", Map.of("server.port", "8080"));
        var env = new ConfigEntry("9090", ConfigOrigin.source("Environment", "SERVER_PORT"));
        var port = new ConfigProperty("server.port", List.of(defaults.load().get("server.port"), env));
        assertEquals("9090", port.value());
        assertEquals("Environment", port.origin().sourceName());
        assertEquals("8080", port.overridden().getFirst().value());
        assertEquals(defaults.name(), port.overridden().getFirst().origin().sourceName());
        ConfigOrigin fallback = new ConfigOrigin.Definition("server.port");
        var keys = Stream.of(port.origin(), fallback).map(origin -> switch (origin) {
            case ConfigOrigin.Source entry -> entry.originalKey();
            case ConfigOrigin.Definition definition -> definition.definitionName();
        }).toList();
        assertEquals(List.of("SERVER_PORT", "server.port"), keys);
    }

    @Test
    void mergeOverlappingBookings() {
        var morning = Range.closedOpen(9, 12);
        assertTrue(morning.contains(9));
        assertFalse(morning.contains(12));

        var merged = Stream.of(morning, Range.closedOpen(11, 14), Range.closedOpen(15, 17))
            .gather(MoreGatherers.collapse(Range::overlaps, Range::span))
            .toList();
        assertEquals(List.of(Range.closedOpen(9, 14), Range.closedOpen(15, 17)), merged);
    }

    @Test
    void buildAnEndpoint() {
        Builder<String> host = () -> "localhost";
        Builder<Integer> port = () -> 8080;
        var endpoint = host.zip(port, (h, p) -> h + ":" + p);
        assertEquals("localhost:8080", endpoint.build());
    }

    @Test
    void readAPortOrUseTheDefault(@TempDir Path directory) throws IOException {
        Files.writeString(directory.resolve("port.txt"), " 443\n");
        FailableFunction<String, Path, IOException> locate = directory::resolve;
        var read = locate.andThenTry(Files::readString).andThen(String::trim);
        assertEquals("443", read.applyOrThrow("port.txt"));

        Try<Integer> port = Try.of(() -> read.applyOrThrow("port.txt")).map(Integer::parseInt);
        assertEquals(443, port.getOrElse(8080));
        assertEquals(8080, Try.of(() -> read.applyOrThrow("missing.txt"))
            .map(Integer::parseInt).getOrElse(8080));
    }

    @Test
    void keepJoinedEmojiIntact() {
        assertEquals("👩‍💻", UnicodeUtils.substringByGraphemes("A👩‍💻B", 1, 2));
    }

    @Test
    void replaceConfigurationAndBoundTheRead(@TempDir Path directory) throws IOException {
        Path config = directory.resolve("config/app.properties");
        FileUtils.writeAtomically(config, "port=8080");
        String text = FileUtils.readUtf8(config, DataSize.ofKibibytes(4));

        assertEquals("port=8080", text);
        assertEquals(DataSize.ofBytes(1536), DataSize.parse("1.5 KiB"));
        assertEquals(DataSize.ofBytes(1500), DataSize.parse("1.5 KB"));
    }

    @Test
    void compareConfigurationSnapshots(@TempDir Path directory) throws IOException {
        var configs = FileQuery.from(directory).recursive()
            .excludeDirectory("target").filesOnly().extension("yaml");
        Snapshotable<DirectorySnapshot, IOException> source = configs;
        var before = source.snapshot();
        FileUtils.writeAtomically(configs.root().resolve("app.yaml"), "port: 8080");
        Difference<Path> changes = before.diff(configs.snapshot());
        assertTrue(changes.hasChanges());
        assertEquals(Set.of(Path.of("app.yaml")), changes.created());
        assertEquals(1, changes.size());
    }

    @Test
    void summarizeAndPreviewConfigurationBackups(@TempDir Path directory) throws IOException {
        var source = directory.resolve("config");
        var backup = directory.resolve("backup");
        FileUtils.writeUtf8(source.resolve("app.yaml"), "port: 8080");
        var configs = FileQuery.from(source).recursive().filesOnly().extension("yaml");
        StatisticsProvider<FileStatistics, IOException> live = configs;
        StatisticsProvider<FileStatistics, RuntimeException> captured = configs.snapshot();
        assertEquals(live.statistics(), captured.statistics());
        assertEquals(DataSize.ofBytes(10), configs.statisticsByExtension().get("yaml").totalSize());

        var options = SyncOptions.builder().dryRun(true).build();
        var preview = DirectorySynchronizer.sync(source, backup, options);
        assertFalse(Files.exists(backup));
        var result = DirectorySynchronizer.sync(source, backup);
        assertEquals(preview.changes(), result.changes());
        assertTrue(DirectoryComparison.compare(source, backup).isIdentical());
    }

    @Test
    void findTheLargestLogsModifiedOnALocalDay(@TempDir Path directory) throws IOException {
        var day = DateTimeRanges.dayOf(LocalDate.of(2026, 12, 15), ZoneId.of("Asia/Shanghai"));
        assertTrue(day.contains(Instant.parse("2026-12-14T16:00:00Z")));
        assertFalse(day.contains(Instant.parse("2026-12-15T16:00:00Z")));

        for (String name : List.of("app.log", "api/access.log", "notes.txt", "target/debug.log")) {
            FileUtils.touch(FileUtils.writeUtf8(directory.resolve(name), name), day.getLowerEndpoint());
        }
        FileUtils.touch(directory.resolve("tomorrow.log"), day.getUpperEndpoint());

        var logs = FileQuery.from(directory)
            .recursive()
            .excludeDirectory("target")
            .filesOnly()
            .filterName(WildcardMatcher.compile("*.log"))
            .modifiedBetween(day);
        try (var files = logs.stream()) {
            var largest = files.collect(MoreCollectors.topK(10, Comparator.comparing(FileInfo::size)));
            assertEquals(List.of("access.log", "app.log"), largest.stream().map(FileInfo::name).toList());
        }
    }

    @Test
    void keepTheFirstEventForEachUser() {
        record Event(int userId, String action) {
        }
        var events = List.of(new Event(7, "login"), new Event(5, "open"), new Event(7, "logout"));
        var first = ListUtils.distinctBy(events, Event::userId);
        assertEquals(List.of(events.get(0), events.get(1)), first);
    }

    @Test
    void compareUsersById() {
        record User(long id, String name) {
        }
        var before = List.of(new User(1, "Bob"), new User(2, "Tom"));
        var after = List.of(new User(1, "Alice"), new User(3, "Sam"));

        var diff = CollectionDiff.byKey(before, after, User::id);
        assertIterableEquals(List.of(new User(3, "Sam")), diff.created().items());
        var change = diff.modified().find(1L).orElseThrow();
        assertEquals(new User(1, "Bob"), change.before());
        assertEquals(new User(1, "Alice"), change.after());
        assertIterableEquals(List.of(2L), diff.deleted().identifiers());
        assertEquals(3L, diff.size());
    }

    @Test
    void auditAndApplySelectedUserChanges() {
        record User(long id, String name, int version) {
        }
        var before = CollectionSnapshot.capture(List.of(new User(1, "Bob", 1), new User(2, "Jo", 1)), User::id);
        var after = CollectionSnapshot.capture(List.of(new User(1, "Alice", 2), new User(2, "Jo", 2),
            new User(3, "Sam", 1)), User::id);
        var names = ObjectDiffer.<User>builder().field("name", User::name).build();
        var diff = before.diff(after, names::equivalent);
        assertEquals(2L, diff.size());
        var edit = diff.modified().find(1L).orElseThrow();
        var fields = names.diff(edit.before(), edit.after());
        assertEquals(Set.of("name"), fields.modifiedFields());
        assertEquals("Bob", fields.find("name").orElseThrow().before());

        var patch = diff.filterIdentifiers(id -> id == 1L).toPatch();
        var updated = patch.applyTo(before.entries());
        assertEquals(new User(1, "Alice", 2), updated.get(1L));
        assertEquals(new User(2, "Jo", 1), updated.get(2L));
        assertFalse(updated.containsKey(3L));
        assertThrows(PatchConflictException.class, () -> patch.applyTo(updated));
        assertEquals(before.entries(), patch.reverse().applyTo(updated));
    }

    @Test
    void findTheTwoLargestIncreases() {
        var gaps = Stream.of(10, 15, 23, 30)
            .gather(MoreGatherers.pairwise((previous, current) -> current - previous))
            .collect(MoreCollectors.topK(2));
        assertEquals(List.of(8, 7), gaps);
    }

    @Test
    void reportInvalidInputWithoutLosingLaterValues() throws Exception {
        record Item(long position, String text, Try<Integer> result) {
        }
        var items = Splitter.on(',').trimResults().splitToStream("80, bad, 443")
            .gather(MoreGatherers.mapIndexed((i, text) ->
                new Item(i + 1, text, Try.of(() -> Integer.parseInt(text)))))
            .toList();
        assertEquals(80, items.getFirst().result().getOrThrow());
        assertEquals(2, items.get(1).position());
        assertEquals("bad", items.get(1).text());
        assertThrows(NumberFormatException.class, items.get(1).result()::getOrThrow);
        assertEquals(443, items.getLast().result().getOrThrow());
    }
}
