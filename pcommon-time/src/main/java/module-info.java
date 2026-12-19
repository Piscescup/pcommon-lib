/**
 * Provides ISO date/time/instant/duration utilities, DST-safe time ranges and
 * lazy period partitioning, configurable business calendars and work schedules,
 * cron schedules, testable clocks, duration and relative-time formatters, and monotonic
 * stopwatches.
 *
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
module io.github.piscescup.pcommon.time {
    requires transitive io.github.piscescup.pcommon.lang;
    requires static org.jetbrains.annotations;

    exports io.github.piscescup.pcommon.time;
    exports io.github.piscescup.pcommon.time.calendar;
    exports io.github.piscescup.pcommon.time.clock;
    exports io.github.piscescup.pcommon.time.cron;
    exports io.github.piscescup.pcommon.time.format;
    exports io.github.piscescup.pcommon.time.measure;
    exports io.github.piscescup.pcommon.time.range;
}
