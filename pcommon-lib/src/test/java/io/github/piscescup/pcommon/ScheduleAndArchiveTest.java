package io.github.piscescup.pcommon;

import io.github.piscescup.pcommon.collect.ListUtils;
import io.github.piscescup.pcommon.config.Config;
import io.github.piscescup.pcommon.config.ConfigDefinition;
import io.github.piscescup.pcommon.diff.TextDiff;
import io.github.piscescup.pcommon.diff.UnifiedDiffFormatter;
import io.github.piscescup.pcommon.io.archive.ZipArchiver;
import io.github.piscescup.pcommon.io.archive.ZipExtractor;
import io.github.piscescup.pcommon.io.file.FileChecksums;
import io.github.piscescup.pcommon.io.file.FileQuery;
import io.github.piscescup.pcommon.io.size.DataSize;
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.lang.range.RangeMap;
import io.github.piscescup.pcommon.lang.range.RangeSet;
import io.github.piscescup.pcommon.stream.MoreCollectors;
import io.github.piscescup.pcommon.stream.StreamUtils;
import io.github.piscescup.pcommon.text.format.TextTemplate;
import io.github.piscescup.pcommon.text.naming.Slugify;
import io.github.piscescup.pcommon.time.cron.CronExpression;
import io.github.piscescup.pcommon.time.range.DateTimeRanges;
import io.github.piscescup.pcommon.util.Lazy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleAndArchiveTest {
    @Test
    void pricesScheduledWorkAcrossBothOffsetsOfAnOverlap() throws IOException {
        var settings = Config.builder().defaults(Map.of("timeZone", "America/New_York",
                "job.zone", "${timeZone}", "job.schedule", "30 1 * * *"))
            .enableInterpolation().build().scope("job.");
        var zone = settings.get(ConfigDefinition.string("zone").map(ZoneId::of));
        var schedule = settings.get(ConfigDefinition.string("schedule").map(CronExpression::parse));
        var date = LocalDate.of(2024, 11, 3);
        var day = DateTimeRanges.dayOf(date, zone);
        var start = date.atStartOfDay(zone);
        var secondHour = start.toInstant().plusSeconds(7200);
        var rates = RangeMap.<Instant, BigDecimal>builder()
            .put(Range.closedOpen(day.getLowerEndpoint(), secondHour), new BigDecimal("0.10"))
            .put(Range.closedOpen(secondHour, day.getUpperEndpoint()), new BigDecimal("0.15"))
            .build();
        var planned = schedule.stream(start).map(ZonedDateTime::toInstant).takeWhile(day::contains).toList();
        assertEquals(2, planned.size());
        assertEquals(3600, planned.getLast().getEpochSecond() - planned.getFirst().getEpochSecond());
        var summary = planned.stream().collect(MoreCollectors.summarizingBigDecimal(rates::get));
        assertEquals(new BigDecimal("0.25"), summary.sum());
        var outage = RangeSet.of(Range.closedOpen(secondHour, secondHour.plusSeconds(3600)));
        var separated = ListUtils.partitionBy(planned, outage::contains);
        assertEquals(List.of(planned.getLast()), separated.getLeft());
        try (var all = StreamUtils.mergeSorted(
            List.of(separated.getLeft().stream(), separated.getRight().stream()), Comparator.naturalOrder())) {
            assertEquals(planned, all.toList());
        }
    }

    @Test
    void verifiesAndRestoresABoundedConfigurationBackup(@TempDir Path temp) throws IOException {
        var config = Config.builder().defaults(Map.of("max", "8 KiB", "name", "Café App")).build();
        DataSize max = config.get(ConfigDefinition.string("max").map(DataSize::parse));
        var name = config.get(ConfigDefinition.string("name").map(Slugify::of));
        var source = Files.createDirectory(temp.resolve("source"));
        var template = TextTemplate.of("name=${name}\nport=${port:8080}\n");
        String previous = template.renderStrict(Map.of("name", name));
        var file = Files.writeString(source.resolve("app.properties"), previous);
        String digest = FileChecksums.sha256(file);
        var zip = temp.resolve(name + ".zip");
        ZipArchiver.builder().maxTotalSize(max).build().archive(FileQuery.from(source).filesOnly(), zip);
        var destination = temp.resolve("restored");
        var builder = ZipExtractor.builder().maxTotalSize(max);
        var preview = builder.dryRun(true).build().extract(zip, destination);
        assertFalse(Files.exists(destination));
        assertEquals(preview.entries(), builder.dryRun(false).build().extract(zip, destination).entries());
        var restored = destination.resolve("app.properties");
        assertTrue(FileChecksums.verify(restored, "SHA-256", digest));
        var current = Config.builder().optionalProperties(restored).build();
        var port = Lazy.of(() -> current.get(ConfigDefinition.integer("port")));
        assertEquals(8080, port.get());
        var next = template.renderStrict(Map.of("name", name, "port", 9090));
        var diff = TextDiff.lines(Files.readString(restored), next);
        assertEquals(2, diff.distance());
        assertTrue(UnifiedDiffFormatter.format(diff).contains("-port=8080\n+port=9090\n"));
    }
}
