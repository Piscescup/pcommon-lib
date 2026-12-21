# pcommon-time

Java 25 time utilities: ISO date/time/instant helpers, DST-safe interval ranges and lazy period partitioning,
configurable business calendars and work schedules, test clocks, exact duration and relative-time formatters, and
deterministic stopwatches.

## Features

- **Core date/time/instant/duration helpers (`time`)**: `DateUtils`, `TimeUtils` (midnight-wrapping wall-clock
  intervals), `DateTimeUtils` (including `toInstantStrict` rejecting DST gaps/overlaps), `InstantUtils` (signed epoch
  microseconds), and `DurationUtils.parse` (compact `1d 2h 30m` and ISO-8601).
- **Business calendars & work schedules (`time.calendar`)**: `BusinessCalendar` (custom weekends, holidays,
  `HolidayProvider`, overriding workdays, O(1) weekly fast-path) and `WorkSchedule` (multi-period daily working hours
  and signed working-duration calculation).
- **Time ranges & lazy partitioning (`time.range`)**: `DateRanges`, `TimeRanges`, and `DateTimeRanges` producing
  `Range<LocalDate>`, `Range<LocalTime>`, `Range<LocalDateTime>`, and DST-aware `Range<Instant>`, plus lazy
  `splitByWeek`/`Month`/`Quarter`/`Year`.
- **Formatting (`time.format`)**: Strict ISO `DateTimeFormats`, exact `DurationFormatter` (`compact`, `chinese`,
  `clock`), and `RelativeTimeFormatter` (`english`, `chinese`).
- **Testable clocks (`time.clock`)**: Thread-safe `MutableClock` and `OffsetClock` sharing atomic state across
  `withZone(...)` views.
- **Cron schedules (`time.cron`)** support five or six fields and stepped lists such as `*/15,59` for minutes.
  Sunday is 0 or 7. Weekday steps without an explicit range stop at Saturday (6). `MON/2` selects Monday, Wednesday and Friday.
  Use `MON-SUN/2` to include the following Sunday.
- **Elapsed-time measurement (`time.measure`)**: `Stopwatch` with named `Lap`s, injectable `Ticker`, and one-shot
  `Stopwatch.measure(...)` returning `Duration` or `TimedResult<T>`.

## Installation

> Version `1.0.0` targets **JDK 25**. To build from source, run `mvn clean install` from the
> repository root to install the parent POM and modules into your local Maven repository.

### Maven

```xml
<dependency>
    <groupId>io.github.piscescup</groupId>
    <artifactId>pcommon-time</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Gradle (Kotlin DSL)

```kotlin
implementation("io.github.piscescup:pcommon-time:1.0.0")
```

To include every `pcommon` module at once, depend on `io.github.piscescup:pcommon-lib` instead.

## Dependencies

- **Project modules (compile/runtime)**:
    - `io.github.piscescup:pcommon-lang` — `Range<T>` and argument/null/state validation.
- **Third-party runtime dependencies**: None.

## Quick Start

Compute a timezone-accurate day interval and count business days with custom holidays:

```java
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.time.calendar.BusinessCalendar;
import io.github.piscescup.pcommon.time.range.DateTimeRanges;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

Range<Instant> day = DateTimeRanges.dayOf(LocalDate.of(2026, 12, 15), ZoneId.of("Asia/Shanghai"));
day.contains(Instant.parse("2026-12-14T16:00:00Z")); // true (local midnight)
day.contains(Instant.parse("2026-12-15T16:00:00Z")); // false (next midnight)

BusinessCalendar calendar = BusinessCalendar.builder()
        .addHoliday(LocalDate.of(2026, 12, 25))
        .build();
LocalDate next = calendar.nextBusinessDay(LocalDate.of(2026, 12, 24)); // 2026-12-28
```

## Examples

### Date, Time, DateTime, Instant & Duration Utilities

```java
import io.github.piscescup.pcommon.time.DateTimeUtils;
import io.github.piscescup.pcommon.time.DateUtils;
import io.github.piscescup.pcommon.time.DurationUtils;
import io.github.piscescup.pcommon.time.InstantUtils;
import io.github.piscescup.pcommon.time.TimeUtils;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;

// ISO calendar boundaries (Monday–Sunday weeks, Q1–Q4)
LocalDate date = LocalDate.of(2026, 5, 13);
DateUtils.startOfWeek(date);          // 2026-05-11 (Monday)
DateUtils.endOfQuarter(date);         // 2026-06-30
DateUtils.quarterOf(date);            // 2
DateUtils.remainingDaysOfYear(date);  // 232

// Midnight-wrapping 24-hour intervals (half-open [start, end))
TimeUtils.isBetween(LocalTime.of(1, 30), LocalTime.of(22, 0), LocalTime.of(6, 0)); // true
TimeUtils.until(LocalTime.of(22, 0), LocalTime.of(6, 0));                          // PT8H

// Strict zone conversion rejects DST spring-forward gaps and fall-back overlaps
Instant instant = DateTimeUtils.toInstantStrict(
        LocalDateTime.of(2026, 6, 1, 12, 0), ZoneId.of("America/New_York"));

// Signed epoch-microsecond conversions (floors toward -infinity for pre-epoch instants)
long micros = InstantUtils.toEpochMicros(instant);
Instant restored = InstantUtils.ofEpochMicros(micros);

// Compact and ISO-8601 duration parsing
Duration timeout = DurationUtils.parse("1d 2h 30m 500ms"); // PT26H30M0.5S
Duration iso = DurationUtils.parse("PT15M");               // PT15M
```

- `DurationUtils.parse` requires descending, non-repeating lowercase units (`d`, `h`, `m`, `s`, `ms`, `us`, `ns`) with
  exact nanosecond representation, or standard ISO-8601 (`P...`). Invalid syntax throws `DateTimeParseException`.
- `DateTimeUtils.toInstantStrict` throws `DateTimeException` whenever `ZoneRules.getValidOffsets(dateTime).size() != 1`.

### Business Calendars & Work Schedules (`time.calendar`)

```java
import io.github.piscescup.pcommon.time.calendar.BusinessCalendar;
import io.github.piscescup.pcommon.time.calendar.WorkSchedule;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

// Explicit workdays override both weekends and holidays (useful for make-up workdays)
BusinessCalendar calendar = BusinessCalendar.builder()
        .weekends(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        .addHoliday(LocalDate.of(2026, 2, 16))
        .addWorkday(LocalDate.of(2026, 2, 14)) // Saturday make-up workday
        .holidayProvider(d -> d.getMonthValue() == 1 && d.getDayOfMonth() == 1)
        .build();

calendar.isBusinessDay(LocalDate.of(2026, 2, 14)); // true
calendar.plusBusinessDays(LocalDate.of(2026, 2, 13), 2); // 2026-02-17
long count = calendar.businessDaysBetween(
        LocalDate.of(2026, 2, 13), LocalDate.of(2026, 2, 18)
    ); // 3 (half-open [start, end))

// Pair a calendar with daily non-overlapping working periods [open, close)
WorkSchedule schedule = WorkSchedule.builder(calendar)
        .addPeriod(LocalTime.of(9, 0), LocalTime.NOON)
        .addPeriod(LocalTime.of(13, 0), LocalTime.of(17, 0))
        .build();

LocalDate mon = LocalDate.of(2026, 3, 2);
Duration worked = schedule.workingDurationBetween(mon.atTime(11, 0), mon.atTime(14, 0));
// PT2H (skips 12:00–13:00 lunch break)
```

- `BusinessCalendar` uses an O(1) weekly calculation when no explicit holidays, workdays, or custom `HolidayProvider`
  are configured, and guards navigation with a 146,097-day (400-year) search limit per step.
- `plusBusinessDays(date, 0)` returns `date` unchanged even if `date` is a non-business day.
- `WorkSchedule` computes durations in local wall-clock time (no DST adjustments). Swapping `start` and `end` negates
  the returned duration.

### Time Ranges & Lazy Partitioning (`time.range`)

```java
import io.github.piscescup.pcommon.lang.range.Range;
import io.github.piscescup.pcommon.time.range.DateRanges;
import io.github.piscescup.pcommon.time.range.DateTimeRanges;
import io.github.piscescup.pcommon.time.range.TimeRanges;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

// Half-open [start, end) date ranges and lazy partitioning
Range<LocalDate> q1 = DateRanges.quarterOf(LocalDate.of(2026, 2, 1)); // [2026-01-01, 2026-04-01)
List<Range<LocalDate>> months = DateRanges.splitByMonth(q1);           // 3 lazy slices
long dayCount = DateRanges.dates(q1).count();                          // 90

// Convert a date range into an Instant range in a target timezone
Range<Instant> q1Utc = DateTimeRanges.atZone(q1, ZoneId.of("UTC"));

// Split an overnight time window at midnight
List<Range<LocalTime>> segments = TimeRanges.splitAtMidnight(
        LocalTime.of(22, 0), LocalTime.of(6, 0));
// [[22:00, 23:59:59.999999999], [00:00, 06:00)]
```

- `DateRanges.splitByWeek/Month/Quarter/Year` return unmodifiable lazy `List` views that compute slices on demand.
- Ranges that include `LocalDate.MAX` or end at `LocalTime.MAX` automatically switch the upper bound to `CLOSED` at the
  maximum representable value.

### Formatting (`DateTimeFormats`, `DurationFormatter`, `RelativeTimeFormatter`)

```java
import io.github.piscescup.pcommon.time.clock.MutableClock;
import io.github.piscescup.pcommon.time.format.DateTimeFormats;
import io.github.piscescup.pcommon.time.format.DurationFormatter;
import io.github.piscescup.pcommon.time.format.RelativeTimeFormatter;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

// Strict ISO formatters (Locale.ROOT, ResolverStyle.STRICT, proleptic year 'uuuu')
String ts = DateTimeFormats.DATE_TIME_MILLIS.format(LocalDateTime.of(2026, 12, 15, 8, 30, 5, 123_000_000));
// "2026-12-15 08:30:05.123"

// Exact duration formatting (no rounding; compact round-trips with DurationUtils.parse)
Duration d = Duration.ofHours(1).plusMinutes(30).plusMillis(250);
DurationFormatter.compact().format(d); // "1h 30m 250ms"
DurationFormatter.chinese().format(d); // "1小时30分钟250毫秒"
DurationFormatter.clock().format(d);   // "01:30:00.25"

// Relative time formatting backed by an explicit Clock
var clock = MutableClock.of(Instant.parse("2026-12-15T12:00:00Z"), ZoneOffset.UTC);
var relativeEn = RelativeTimeFormatter.english(clock);
relativeEn.format(Instant.parse("2026-12-15T11:55:00Z")); // "5 minutes ago"
relativeEn.format(Instant.parse("2026-12-15T13:00:00Z")); // "in 1 hour"
```

### Test Clocks (`MutableClock` & `OffsetClock`)

```java
import io.github.piscescup.pcommon.time.clock.MutableClock;
import io.github.piscescup.pcommon.time.clock.OffsetClock;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

MutableClock clock = MutableClock.of(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
MutableClock tokyoView = clock.withZone(ZoneId.of("Asia/Tokyo")); // shares the same atomic instant
clock.advance(Duration.ofMinutes(10));
tokyoView.instant(); // 2026-01-01T00:10:00Z

OffsetClock shifted = OffsetClock.of(Clock.systemUTC(), Duration.ofHours(2));
shifted.adjust(Duration.ofMinutes(-30)); // offset is now PT1H30M
```

- `MutableClock.advance(...)` requires a non-negative duration (use `setInstant(...)` to rewind). Both `MutableClock`
  and `OffsetClock` are thread-safe and share their atomic state across `withZone(...)` views.

### Elapsed-Time Measurement (`Stopwatch`, `Ticker`, `TimedResult`)

```java
import io.github.piscescup.pcommon.time.measure.Stopwatch;
import io.github.piscescup.pcommon.time.measure.TimedResult;
import java.time.Duration;

Stopwatch watch = Stopwatch.startNew();
// ... phase 1 work ...
Duration parseTime = watch.lap("parse");
// ... phase 2 work ...
Duration writeTime = watch.lap("write");
Duration total = watch.stop().elapsed();
var allLaps = watch.laps(); // unmodifiable snapshot of Stopwatch.Lap(name, elapsed)

// One-shot measurement with return value
TimedResult<Integer> measured = Stopwatch.measure(() -> 21 * 2);
measured.value();   // 42
measured.elapsed(); // elapsed Duration
```

- `lap(name)` checks that the stopwatch is running and the name is non-blank before reading the ticker. An invalid name
  leaves the lap list and timing state unchanged.
- `Stopwatch` is intended for single-thread use. Stopped intervals do not count toward `elapsed()` or lap durations;
  calling `start()` on a stopped stopwatch resumes accumulation.
- Inject a custom `Ticker` (e.g., `Stopwatch.startNew(myTicker)`) for deterministic unit tests.

## Package Overview

| Package                                     | Key Types                                                                  | Purpose                                                                                              |
|---------------------------------------------|----------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------|
| `io.github.piscescup.pcommon.time`          | `DateUtils`, `TimeUtils`, `DateTimeUtils`, `InstantUtils`, `DurationUtils` | Core calendar boundaries, midnight windows, strict zone conversion, micros, compact duration parsing |
| `io.github.piscescup.pcommon.time.calendar` | `BusinessCalendar`, `HolidayProvider`, `WorkSchedule`                      | Business-day arithmetic and daily working-hour schedules                                             |
| `io.github.piscescup.pcommon.time.clock`    | `MutableClock`, `OffsetClock`                                              | Thread-safe controllable and shifted `Clock` implementations                                         |
| `io.github.piscescup.pcommon.time.cron`     | `CronExpression`                                                           | Schedule matching and upcoming occurrences in an explicit time zone                                 |
| `io.github.piscescup.pcommon.time.format`   | `DateTimeFormats`, `DurationFormatter`, `RelativeTimeFormatter`            | Strict ISO patterns, exact duration formatters, relative-time strings                                |
| `io.github.piscescup.pcommon.time.measure`  | `Stopwatch`, `Ticker`, `TimedResult`                                       | Monotonic lap timing and one-shot execution measurement                                              |
| `io.github.piscescup.pcommon.time.range`    | `DateRanges`, `TimeRanges`, `DateTimeRanges`                               | Time `Range` factories, date streaming, and lazy period splitting                                    |
