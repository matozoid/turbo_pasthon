// The answers of the JDK for CalendarDates.pst: `java CalendarDates.java > calendardates.txt`.
// Left out is where Java 21 is wrong (docs/java-time.md): the day of the quarter, the range of the ISO week-based year,
// setting the week in the last year of a Japanese era, and whole hours between date-times.
import java.time.*;
import java.time.chrono.*;
import java.time.temporal.*;
import java.util.*;
import static java.time.temporal.ChronoField.*;

class CalendarDates {
    static StringBuilder out = new StringBuilder();
    static void say(Object... xs) { for (Object x : xs) out.append(x).append(' '); out.setLength(out.length() - 1); out.append('\n'); }
    public static void main(String[] args) {
        Chronology[] all = {JapaneseChronology.INSTANCE, MinguoChronology.INSTANCE, ThaiBuddhistChronology.INSTANCE, HijrahChronology.INSTANCE};
        List<TemporalField> fields = new ArrayList<>(List.of(DAY_OF_WEEK, ALIGNED_DAY_OF_WEEK_IN_MONTH, ALIGNED_DAY_OF_WEEK_IN_YEAR, DAY_OF_MONTH, DAY_OF_YEAR, EPOCH_DAY, ALIGNED_WEEK_OF_MONTH, ALIGNED_WEEK_OF_YEAR, MONTH_OF_YEAR, PROLEPTIC_MONTH, YEAR_OF_ERA, YEAR, ERA,
            IsoFields.QUARTER_OF_YEAR, IsoFields.WEEK_OF_WEEK_BASED_YEAR, IsoFields.WEEK_BASED_YEAR, JulianFields.JULIAN_DAY));
        for (WeekFields w : new WeekFields[] {WeekFields.ISO, WeekFields.SUNDAY_START, WeekFields.of(DayOfWeek.SATURDAY, 5)}) fields.addAll(List.of(w.dayOfWeek(), w.weekOfMonth(), w.weekOfYear(), w.weekOfWeekBasedYear(), w.weekBasedYear()));
        List<TemporalUnit> units = new ArrayList<>(List.of(ChronoUnit.DAYS, ChronoUnit.WEEKS, ChronoUnit.MONTHS, ChronoUnit.YEARS, ChronoUnit.DECADES, ChronoUnit.CENTURIES, ChronoUnit.MILLENNIA, IsoFields.QUARTER_YEARS));
        LocalDate[] days = {LocalDate.of(1884, 3, 1), LocalDate.of(1912, 7, 29), LocalDate.of(1912, 7, 30), LocalDate.of(1989, 1, 8),
            LocalDate.of(2000, 2, 29), LocalDate.of(2019, 4, 30), LocalDate.of(2023, 7, 19), LocalDate.of(2026, 1, 1), LocalDate.of(2173, 11, 25)};
        for (Chronology c : all) {
            say(c, c.getCalendarType(), c.eras().size());
            for (TemporalField f : fields) if (f instanceof ChronoField g && !(c == all[0] && (("" + f).startsWith("Aligned") || g == YEAR_OF_ERA))) say(f, c.range(g));
            for (LocalDate day : days) {
                ChronoLocalDate d = c.date(day);
                say(d, d.lengthOfMonth(), d.lengthOfYear(), d.isLeapYear(), d.toEpochDay(), d.getEra().getValue(), c.prolepticYear(d.getEra(), d.get(YEAR_OF_ERA)));
                for (TemporalField f : fields) say(f, d.isSupported(f) ? d.getLong(f) + " " + (c == all[0] && f == YEAR_OF_ERA && d.get(ERA) == 3 || f == IsoFields.WEEK_BASED_YEAR ? "" : d.range(f)) : "-");
                for (TemporalField f : fields) if (d.isSupported(f) && !(c == all[0] && f == DAY_OF_YEAR && d.get(YEAR_OF_ERA) == 1)) for (long v : new long[] {1, 2, 5, 7}) {
                    if ((f == YEAR || f == ERA || f == PROLEPTIC_MONTH || f == YEAR_OF_ERA || ("" + f).startsWith("WeekBasedYear")) && c != all[1] && c != all[2] || f == ERA && v > 1) continue;
                    if (f == IsoFields.QUARTER_OF_YEAR && v > 4 || f == JulianFields.JULIAN_DAY && c != all[1] && c != all[2] || f == ALIGNED_WEEK_OF_MONTH && v > 5 || ("" + f).startsWith("WeekOfMonth") && v > 5) continue;
                    if (c == all[0] && ("" + f).startsWith("WeekOfWeekBasedYear[")) continue;
                    try { say(f, v, d.with(f, v)); } catch (DateTimeException e) { say(f, v, "none"); }
                }
                for (TemporalUnit u : units) for (long n : new long[] {1, -1, 3, 13, -25}) try { say(u, n, d.plus(n, u)); } catch (DateTimeException e) { say(u, n, "none"); }
                for (LocalDate end : days) say(d.until(end), d.until(end, ChronoUnit.WEEKS), d.until(end, ChronoUnit.MONTHS), d.until(end, ChronoUnit.YEARS), d.until(end, ChronoUnit.DECADES), d.until(end, ChronoUnit.ERAS));
                say(d.with(TemporalAdjusters.firstDayOfMonth()), d.with(TemporalAdjusters.lastDayOfMonth()), d.with(TemporalAdjusters.firstDayOfNextMonth()).get(MONTH_OF_YEAR), d.with(TemporalAdjusters.dayOfWeekInMonth(-2, DayOfWeek.TUESDAY)), d.with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.TUESDAY)), d.with(TemporalAdjusters.next(DayOfWeek.MONDAY)), d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
                ChronoLocalDateTime<?> t = d.atTime(LocalTime.of(23, 30));
                say(t, t.plus(45, ChronoUnit.MINUTES), t.minus(2, ChronoUnit.HALF_DAYS), t.plus(1, ChronoUnit.MONTHS), t.plus(Duration.ofDays(3)), t.plus(c.period(0, 1, 2)), t.with(HOUR_OF_DAY, 3), t.with(DAY_OF_MONTH, 3), t.until(c.localDateTime(LocalDateTime.of(2024, 1, 1, 0, 0)), ChronoUnit.MINUTES), t.toEpochSecond(ZoneOffset.ofHours(2)));
                ChronoZonedDateTime<?> z = t.atZone(ZoneOffset.ofHours(9));
                say(z, z.plus(45, ChronoUnit.MINUTES), z.plus(1, ChronoUnit.MONTHS), z.withZoneSameInstant(ZoneOffset.UTC), z.toInstant(), z.with(OFFSET_SECONDS, 3600), z.getLong(INSTANT_SECONDS));
            }
        }
        HijrahChronology h = HijrahChronology.INSTANCE;
        for (int y = 1300; y <= 1600; y++) { StringBuilder b = new StringBuilder(); for (int m = 1; m <= 12; m++) b.append(h.date(y, m, 1).lengthOfMonth()).append(' '); say(y, h.date(y, 1, 1).toEpochDay(), h.date(LocalDate.ofEpochDay(h.date(y, 1, 1).toEpochDay() + 353)), h.isLeapYear(y), b.toString().trim()); }
        for (int s = -1; s <= 1; s++) for (Chronology c : all) { ChronoPeriod p = c.period(1, 14 * s, 3); say(p, p.normalized(), p.negated(), p.multipliedBy(3), p.plus(p), p.minus(c.period(0, 1, 1)), p.isZero(), p.isNegative(), p.get(ChronoUnit.MONTHS)); }
        String text = out.toString();
        for (DayOfWeek d : DayOfWeek.values()) text = text.replace(d.name(), d.name().charAt(0) + d.name().substring(1).toLowerCase());
        System.out.print(text);
    }
}
