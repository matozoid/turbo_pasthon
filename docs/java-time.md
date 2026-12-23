# Dates and times after `java.time`: the names (#452)

What each public method of the JDK's `java.time` is called in Pasthon. Proposed by Claude and agreed with the user, 2026-12-22. It is
what #452 was built by. SPEC §14 describes the units; this is for who knows Java, and says where ours differs from it.

The rule is the user's: it functions the same as in the JDK, in Pasthon's style, and no functionality is lost. The methods are
those that `javap` gives for Java 27. It was built after Java 21; #453 added what came since.

## Units

| Unit | Has |
|---|---|
| `Time` | the values, their arithmetic, and reading and writing them as ISO 8601. It asks nothing of the system. |
| `TimeFormat` | `DateTimeFormatter`, its builder, and `format` and `parse` with one |
| `Calendars` | the Japanese, Minguo, Thai Buddhist and Hijrah calendars, with the table of the last |
| `Clock` | clocks, `now`, and the zones of the system by name |

Units can't use each other in a circle (`E0107`), so `Clock` uses `Time`, `Calendars` uses both, and `TimeFormat` uses all three.

## What goes for every type

| JDK | Pasthon | Why |
|---|---|---|
| `X.of(...)` | `x(...)`: `localDate(2026, 12, 22)`, `yearMonth(2026, 12)` | §2.5, making a value |
| `ofX(...)` | the same name; the type before it where several give one: `LocalDate.ofInstant(i, zone: z)` | §4.10 |
| `getX()` | `x()`: `d.year()` | §2.5, no `get` |
| `Nano`, `Milli` in a name | `Nanosecond`, `Millisecond`: `t.nanosecond()`, `ofMilliseconds(n)` | §2.5, whole words |
| `X.parse(text)` | `X.parse(text)`, a `Result` | §12 |
| `X.parse(text, formatter)`, `x.format(formatter)` | the same, from `TimeFormat`; a pattern as a text will do for the formatter | as now |
| `X.now()`, `now(ZoneId)`, `now(Clock)` | the same: `LocalDate.now()`, from `Clock` | §4.10 |
| `plus(amount)`, `minus(amount)` with a `Duration` or `Period` | `x + amount`, `x - amount` | §4.4 |
| `plus(n, unit)`, `minus(n, unit)` | `x.plusUnits(n, unit: u)`, `x.minusUnits(n, unit: u)` | `plus` is `+`, and takes two values (`E0730`) |
| `plusDays(n)`, `minusHours(n)`, ... | the same, each one | |
| `withYear(n)`, `withDayOfMonth(n)`, ... | the same, each one | |
| `with(adjuster)` | `d.with(adjuster)`, which is a `function(LocalDate): LocalDate` | |
| `get(field)`, `getLong(field)` | `x.get(field)`; both are an `Integer` | one integer type |
| `with(field, n)`, `isSupported(field)`, `isSupported(unit)`, `range(field)` | the same | |
| `until(end, unit)` | `a.unitsUntil(b, unit: u)` | `until` is a word of the language |
| `truncatedTo(unit)` | the same | |
| `compareTo`, `equals`, `hashCode` | `compare`, `=`, `hash`: `a < b`, and a key of a `Map` | §4.4 |
| `isBefore`, `isAfter`, `isEqual` | `<`, `>`, `=`, but see `ZonedDateTime` | |
| `toString` | `toString`, `"{x}"`, with the JDK's text | |
| `from(temporal)` | `toX()`: `dt.toLocalDate()` | §2.5; what can't be converted doesn't compile |
| `query(q)`, `adjustInto(t)`, `addTo(t)`, `subtractFrom(t)` | none: they are how the JDK's interfaces call each other. `x.toX()`, `t.with(...)`, also with a `Month`, a `Year` and the like, `t + amount` and `t - amount` do it | |
| `getChronology()`, `getEra()` | `get(ChronoField.Era)`; `chronology()` and `era()` of a `ChronoLocalDate`, in `Calendars` | |
| `values()`, `valueOf(name)` | what each enum has (§4.6) | |

A value out of range, or a field that a type doesn't have, is a panic, with the JDK's message. `isValidDate(y, month: m, day: d)`
and `isValidTime` stay, to ask first about numbers from outside.

## Type by type

What the table above doesn't say already.

**`Instant`**: `ofEpochSecond(s, nanoseconds: n)`, `ofEpochMillisecond(ms)` for `ofEpochMilli`; `epochSecond()`, `nanosecond()`,
`toEpochMillisecond()` for `toEpochMilli`; `atOffset(o)`, `atZone(z)`; `plusSaturating(d)`. `Duration.between(a, b)` for the `until` that takes only an `Instant`.

**`Duration`**: `ofDays` to `ofNanoseconds`, `ofUnits(n, unit: u)` for `of`; `Duration.between(a, b)`. `seconds()`, `nanosecond()` for
`getSeconds` and `getNano`; `toDays()`, `toHours()`, `toMinutes()`, `toSeconds()`, `toMilliseconds()`, `toNanoseconds()`; `toDaysPart()`,
`toHoursPart()`, `toMinutesPart()`, `toSecondsPart()`, `toMillisecondsPart()`, `toNanosecondsPart()`. `d * n` for `multipliedBy`, `d div n` and
`d div other` for `dividedBy` if a routine can be `div`, else `dividedBy`; `-d` for `negated`, `abs(d)`. `isZero`, `isPositive`, `isNegative`,
`withSeconds`, `withNanoseconds`. `Duration.min()` and `Duration.max()` for `MIN` and `MAX`. `getUnits` with `get(unit)`: `units()`.

**`Period`**: `period(years: 1, months: 2)`, `ofYears(n)`, `ofMonths`, `ofWeeks`, and `period(days: n)` for `ofDays`, so that `ofDays(3)` stays
a `Duration`; `Period.between(a, b)`; `years()`, `months()`, `days()`,
`withYears` and the like, `p + q`, `p - q`, `p * n`, `-p`, `normalize()` for `normalized`, `toTotalMonths()`, `isZero`, `isNegative`, `units()`.
It has no order, as in the JDK.

**`LocalDate`**: `localDate(y, m, d)`, also with a `Month`; `ofYearDay(y, day: n)`, `ofEpochDay(n)`, `LocalDate.ofInstant`. `month()` is a `Month`,
`monthValue()` the number; `dayOfMonth()`, `dayOfYear()`, `dayOfWeek()`; `isLeapYear()`, `lengthOfMonth()`, `lengthOfYear()`; `a.periodUntil(b)` is a
`Period`; `datesUntil(end, step: p)` an iterator; `atTime(t)`, `atTime(9, minute: 30)`, `atStartOfDay()`, `atStartOfDay(zone)`; `toEpochDay()`,
`toEpochSecond(time, offset: o)`.

**`LocalTime`**: `localTime(9, 30)`, `ofSecondOfDay(n)`, `ofNanosecondOfDay(n)`, `LocalTime.ofInstant`; `hour()` to `nanosecond()`; `atDate(d)`, `atOffset(o)`;
`toSecondOfDay()`, `toNanosecondOfDay()`, `toEpochSecond(date, offset: o)`. The constants are `midnight()`, `noon()`, `LocalTime.min()`, `LocalTime.max()`.

**`LocalDateTime`**: `localDateTime(date, time: t)`, and with the numbers; `LocalDateTime.ofEpochSecond(s, nanosecond: n, offset: o)`, `ofInstant`;
`toLocalDate()`, `toLocalTime()`, `atZone(z)`, `atOffset(o)`, `toInstant(offset)`, `toEpochSecond(offset)`.

**`ZonedDateTime`** (now `DateTime`): `zonedDateTime(local, zone: z)`, and with the numbers; `ofLocal(local, zone: z, preferred: o)`,
`ZonedDateTime.ofInstant`, `ofStrict(local, offset: o, zone: z)`, a `Result`; `offset()`, `zone()`; `withEarlierOffsetAtOverlap()`,
`withLaterOffsetAtOverlap()`, `withZoneSameLocal(z)`, `withZoneSameInstant(z)`, `withFixedOffsetZone()`; `toLocalDateTime()`, `toLocalDate()`,
`toLocalTime()`, `toOffsetDateTime()`, `toInstant()`, `toEpochSecond()`.

It keeps `a.isBefore(b)`, `a.isAfter(b)` and `a.isEqual(b)`, as `OffsetDateTime` and `OffsetTime` do. In the JDK they aren't what `compareTo` and `equals`
say: 12:00 in Amsterdam and 11:00 in UTC are one moment, so `isBefore` and `isAfter` are both false and `isEqual` is true, but
`equals` is false and `compareTo` gives 1 (tried in Java 21). `<` and `=` are `compareTo` and `equals`.

**`OffsetDateTime`**: as `ZonedDateTime`, with an offset for the zone; `withOffsetSameLocal(o)`, `withOffsetSameInstant(o)`, `atZoneSameInstant(z)`,
`atZoneSimilarLocal(z)`, `toOffsetTime()`, `toZonedDateTime()`; `timeLineOrder()` is a comparison to sort by. **`OffsetTime`**: the same, with
`atDate(d)`, `toLocalTime()`, `toEpochSecond(date)`.

**`Year`**: `year(2026)` makes one, `value()`, `isLeap()`, and `isLeapYear(n)` for the static `isLeap`; `length()`, `isValidMonthDay(md)`, `atDay(n)`,
`atMonth(m)`, `atMonthDay(md)`. **`YearMonth`**: `isValidDay(n)`, `lengthOfMonth()`, `lengthOfYear()`, `isLeapYear()`, `atDay(n)`, `atEndOfMonth()`.
**`MonthDay`**: `isValidYear(y)`, `atYear(y)`, `dayOfMonth()`, `month()`, `monthValue()`, `with(month)`.

**`Month`**, **`DayOfWeek`** (now `Weekday`): enums. `Month.of(3)` is `monthOf(3)`, and `dayOfWeekOf(1)`, as `month(...)` is the part of a date; `value()`,
`displayName(style, names: n)`, `m.plusMonths(n)` and `d.plusDays(n)` for `plus`, `minusMonths` and `minusDays` for `minus`; `length(leapYear)`,
`minLength()`, `maxLength()`, `firstDayOfYear(leapYear)`, `firstMonthOfQuarter()`.

**`ZoneId`** (now `Zone`): `zoneId("Europe/Amsterdam")`, a `Result`, from `Clock`, also with `aliases`; `ofOffset(prefix, offset: o)`, `systemDefault()`,
`availableZoneIds()`; `id()`, `displayName(style, names: n)`, `rules()`, `normalize()` for `normalized`. `tzif` and `posixZone` stay, to make one from data,
and `abbreviation(at)`, such as `CET`. `ZonedDateTime.parse(text, find: f)` and `ZoneId.parse(text, find: f)` get the regions from a function, such as `zoneId`.
**`ZoneOffset`**: `ZoneOffset.parse("+01:00")` for `of`; `zoneOffset(hours: 1, minutes: 30)` for `ofHours`, `ofHoursMinutes` and
`ofHoursMinutesSeconds`, so that `ofHours(2)` stays a `Duration`; `ofTotalSeconds(n)`; `totalSeconds()`, `id()`, `rules()`; `utc()`.

**`ZoneRules`**: `zoneRules(...)`; `isFixedOffset()`, `offset(at)` for an `Instant` or a `LocalDateTime`, `validOffsets(local)`, `transition(local)`, an `Option`;
`standardOffset(i)`, `daylightSavings(i)`, `isDaylightSavings(i)`, `isValidOffset(local, offset: o)`, `nextTransition(i)`, `previousTransition(i)`, each an
`Option`; `transitions()`, `transitionRules()`. **`ZoneOffsetTransition`**: `instant()`, `toEpochSecond()`, `dateTimeBefore()`, `dateTimeAfter()`, `offsetBefore()`,
`offsetAfter()`, `duration()`, `isGap()`, `isOverlap()`, `isValidOffset(o)`. **`ZoneOffsetTransitionRule`**: `month()`, `dayOfMonthIndicator()`, `dayOfWeek()`,
`localTime()`, `isMidnightEndOfDay()`, `timeDefinition()`, `standardOffset()`, `offsetBefore()`, `offsetAfter()`, `createTransition(year)`.

**`Clock`**, with **`InstantSource`**: one record that holds how to read the time, as a trait can't be the type of a value (`E0420`). `systemClock(zone)` for
`system`, `systemUTC`, `systemDefaultZone`; `fixedClock(i, zone: z)` for `fixed`, `offsetClock(c, by: d)` for `offset`, `tickClock(c, every: d)` for `tick`,
`tickMillis`, `tickSeconds` and `tickMinutes`; `clock(read, zone: z)` for one of your own; `instant()`, `toEpochMillisecond()` for `millis`,
`zone()`, `withZone(z)`. The zone may be left out, which is an `InstantSource`. `LocalDate.now()`, `LocalDate.now(zone)` and `LocalDate.now(clock)`, for each
type with a `now`; that of an `Instant` is `Instant.now()`. `=` of two clocks is `equals`.

**`DateTimeFormatter`**: `ofPattern(p)`, with `names` for the `Locale`; `localizedDate(style)`, `localizedTime(style)` and `localizedDateTime(date, time: style)` for
`ofLocalizedDate`, `ofLocalizedTime`, `ofLocalizedDateTime`, and `ofLocalizedPattern(skeleton)`; the 15 constants, `ISO_LOCAL_DATE` to `RFC_1123_DATE_TIME`, are `isoLocalDate()` to `rfc1123DateTime()`. `names()`, `withNames(n)`
for `getLocale` and `withLocale`, and `localizedBy(n)`, which takes the digits of the language too; `decimalStyle()`, `zone()`, `resolverStyle()`, `resolverFields()`, each with its `withDecimalStyle`, `withZone`,
`withResolverStyle`, `withResolverFields`; `chronology()`, `withChronology(c)`. `f.format(x)`, `f.formatTo(x, var into)`;
`f.parse(text)` gives a `ParsedFields`, whose fields are read with `get` and which has `toLocalDate()` and the like, each a `Result`; that is
also `parseBest`. `parseUnresolved(text, var position)`. `ParsedFields` has `excessDays()` and `leapSecond()` for `parsedExcessDays` and `parsedLeapSecond`.
`toFormat` is for `java.text`, which we don't have. `readPattern(p)` isn't in the JDK: it is `ofPattern` with a `Result`, for a pattern that a user typed.
`english()` is built in, and `dateNames("nl")` of `lib/icu` gives another language; with `readsZones: true` a text can have the names of zones in it.

**`DateTimeFormatterBuilder`**: `dateTimeFormatterBuilder()`, and every method by its own name, with `var this`: `parseCaseSensitive`, `parseCaseInsensitive`,
`parseStrict`, `parseLenient`, `parseDefaulting`, `appendValue`, `appendValueReduced`, `appendFraction`, `appendText`, `appendInstant`, `appendOffsetId`,
`appendOffset`, `appendLocalizedOffset`, `appendZoneId`, `appendZoneRegionId`, `appendZoneOrOffsetId`, `appendZoneText`, `appendGenericZoneText`,
`appendLocalized`, `appendLiteral`, `appendDayPeriodText`, `append`, `appendOptional`, `appendPattern`, `padNext`, `optionalStart`, `optionalEnd`,
`appendChronologyId`, `appendChronologyText`, `toFormatter`. `localizedDateTimePattern(...)` for `getLocalizedDateTimePattern`.

**`DecimalStyle`**: `decimalStyle(zeroDigit: '0', ...)`, and `ofNames(n)` for `of(Locale)`, `ofDefaultLocale`, `getAvailableLocales`; `zeroDigit()`,
`positiveSign()`, `negativeSign()`, `decimalSeparator()`, each with its `withZeroDigit`, `withPositiveSign`, `withNegativeSign`, `withDecimalSeparator`.
**`ResolverStyle`**, **`FormatStyle`**, **`TextStyle`**, **`SignStyle`**: enums, `TextStyle` with `isStandalone()`, `asStandalone()` as `toStandalone()`, `asNormal()` as `toNormal()`.

**`ChronoUnit`**: an enum, `duration()`, `isDurationEstimated()`, `isDateBased()`, `isTimeBased()`; `u.between(a, b)` is `a.unitsUntil(b, unit: u)`, `addTo` is `plusUnits`,
`isSupportedBy(x)` is `x.isSupported(u)`. **`ChronoField`**: an enum, `displayName(names)`, `baseUnit()`, `rangeUnit()`, `range()`, `isDateBased()`,
`isTimeBased()`, `checkValidValue(n)` and `checkValidIntValue(n)` as one, a `Result`; `isSupportedBy`, `rangeRefinedBy`, `getFrom` and `adjustInto` are `isSupported`,
`range`, `get` and `with` of the value.

**`IsoFields`**, **`JulianFields`**: constants there, members of enums here. A field is `ChronoField | IsoField | JulianField | WeekField`, a union,
and a unit `ChronoUnit | IsoUnit`, for `WeekBasedYears` and `QuarterYears`. The JDK lets a program add its own fields and units, which a union doesn't.
**`WeekFields`**: `isoWeeks()` for `ISO`, `sundayStart()`, `weekFields(firstDay, minimalDays: n)`, `ofNames(n)` for a locale; `firstDayOfWeek()`, `minimalDaysInFirstWeek()`, `dayOfWeek()`, `weekOfMonth()`,
`weekOfYear()`, `weekOfWeekBasedYear()`, `weekBasedYear()`. **`ValueRange`**: `valueRange(...)`, `minimum()`, `largestMinimum()`, `smallestMaximum()`, `maximum()`,
`isFixed()`, `isIntValue()`, `n in range` for `isValidValue` and, as we have one integer type, `isValidIntValue`; `checkValidValue`, `checkValidIntValue`.

**`TemporalAdjusters`**: `firstDayOfMonth`, `lastDayOfMonth`, `firstDayOfNextMonth`, `firstDayOfYear`, `lastDayOfYear`, `firstDayOfNextYear`, `firstInMonth(day)`,
`lastInMonth(day)`, `dayOfWeekInMonth(n, day: d)`, all by their own names; `next`, `nextOrSame`, `previous`, `previousOrSame` are `nextDayOfWeek(day)`,
`nextOrSameDayOfWeek`, `previousDayOfWeek`, `previousOrSameDayOfWeek`, as `next` is what a `for` calls (`E0730`). `ofDateAdjuster(f)` is `f` itself.

**`Interval`** isn't in the JDK. It stays, by ThreeTen-Extra's rules (#258).

## Texts that change

Tried in Java 21 and in Pasthon on 2026-12-22:

| | JDK, and ours | Before #452 |
|---|---|---|
| `"{localTime(9, 0)}"` | `09:00` | `09:00:00` |
| a duration of -1.5 s | `PT-1.5S` | `-PT1.500S` |
| `Duration.parse("P1DT-1H")` | 23 hours | an error |
| `LocalDate.parse("1-3-2026", "dd-MM-yyyy")` | an error | 1 March 2026 |
| `LocalDate.parse("31-02-2026", "dd-MM-yyyy")` | 28 February | an error |

## The other calendars

`Calendars` has `JapaneseDate`, `MinguoDate`, `ThaiBuddhistDate` and `HijrahDate`, each with its era. The first three are the ISO date with
another year. `ChronoLocalDate` is a union of these four and `LocalDate`.

| JDK | Pasthon |
|---|---|
| `JapaneseDate.of(y, m, d)`, `of(era, y, m, d)`, `ofYearDay(...)`, `now(...)` | `japaneseDate(y, month: m, day: d)`, with the era first, or with `dayOfYear`; `JapaneseDate.now(...)`; the same for each |
| `JapaneseDate.from(date)`, `LocalDate.from(date)` | `date.toJapaneseDate()`, `date.toLocalDate()` |
| `getEra()`, `getChronology()`, `lengthOfMonth()`, `isLeapYear()`, `get`, `with`, `plus`, `until` | `era()`, `chronology()`, and the names that a `LocalDate` has |
| `JapaneseChronology.INSTANCE` and the other four | `Chronology.Japanese`, `Minguo`, `ThaiBuddhist`, `Hijrah`, `Iso`: an enum |
| `Chronology.of(id)`, `ofLocale(l)`, `getAvailableChronologies()` | `chronology(id)`, a `Result`; `chronologyOfLocale(tag)`, a `Result`; a `for` over the enum |
| `date`, `dateYearDay`, `dateEpochDay`, `dateNow`, `localDateTime`, `zonedDateTime`, `period`, `isLeapYear`, `prolepticYear`, `eraOf`, `eras`, `range`, `epochSecond` of a `Chronology` | the same names |
| `getDisplayName(style, locale)` of a `Chronology` or an era | `displayName`, in `TimeFormat` |
| `ChronoLocalDateTime<D>`, `ChronoZonedDateTime<D>`, `ChronoPeriod` | the same names, `ChronoLocalDateTime[D]` |
| `IsoEra.CE`, `JapaneseEra.REIWA`, ... | `IsoEra.Ce`, `JapaneseEra.Reiwa`; `value()` |
| `TemporalAdjusters.lastDayOfMonth()` on such a date | `lastDayOfMonth[HijrahDate]()`: the type of the date has to be named |

`withChronology(c)` of a formatter writes and reads dates of a calendar. A `ParsedFields` has `chronology()`, `toChronoLocalDate()` and
`toJapaneseDate()` and the like. `dateNames(locale)` of `lib/icu` has the names of the calendars too.

Not in the JDK: `isValidDate` and `lengthOfMonth(year, month: m)` of a `Chronology`, to ask first about numbers from outside, and `firstDay()` of a
`JapaneseEra`. Left out: a calendar of a program's own (`AbstractChronology`), which the enum doesn't allow, and an era of Japan that is given to Java as a
property of the system.

For `HijrahDate` ThreeTen-Backport is no source: it calculates by an older method, and the JDK has the Umm al-Qura calendar of
the years 1300 to 1600. Java 21 refused all 13 dates tried from the backport's tests. So the lengths of the months were asked of
Java, and its answers are the tests.

**Where Java 21 has it wrong**, and ours differs:

- A text with the time 24:00 and a date of another calendar is refused, with "Chronology mismatch". Ours is the next day, as with an ISO date.
- `unitsUntil` in hours of a `ChronoLocalDateTime` counts one too many when the time of day of the end is the earlier one.
- `IsoFields.DAY_OF_QUARTER` of a Minguo, Thai or Japanese date asks whether the calendar's own year is a leap year, so it is a day off in some
  years, and negative in the first year of a Japanese era.
- `HijrahChronology.dateYearDay(1445, 0)` is a day of 1444, and the year 1601 gives an `ArrayIndexOutOfBoundsException`. Ours refuses both.
- `MinguoDate.with(ERA, n)` takes any `n`. Ours takes 0 and 1.
- The week of a week-based year can't be set in the last year of a Japanese era.
- The last years of the range of a `JapaneseDate` come from an overflow in `java.util.Calendar`.

## Decided

- **Order**: the basic types, the zones, the formatter, the calendars. #452 closes when all four are done. It is built in a
  worktree, and master gets it when it is complete.
- **Languages**: English in `TimeFormat`. Any other is a `DateNames`, which a new routine in `lib/icu` fills for each
  locale, so that a program that needs only English carries no tables. The names can differ from the JDK's by the version of the
  data: ICU's and Java's both come from CLDR.
- **No fields and units of a program's own**, which Java allows by implementing `TemporalField`. They are unions here, so that
  they can be labels in a `case`. It is the one thing that is lost, and the user agreed to it.
