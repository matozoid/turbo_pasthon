// The answers of the JDK for Dates.pst: `java Dates.java > dates.txt`.
import java.time.*;
import java.time.temporal.*;
import java.util.*;

class Dates {
    static StringBuilder out = new StringBuilder();
    static void say(Object... xs) { for (Object x : xs) out.append(x).append(' '); while (out.length() > 0 && out.charAt(out.length() - 1) == ' ') out.setLength(out.length() - 1); out.append('\n'); }
    static final TemporalField[] FIELDS;
    static final TemporalUnit[] UNITS;
    static {
        List<TemporalField> fs = new ArrayList<>(List.of(ChronoField.values()));
        fs.addAll(List.of(IsoFields.DAY_OF_QUARTER, IsoFields.QUARTER_OF_YEAR, IsoFields.WEEK_OF_WEEK_BASED_YEAR, IsoFields.WEEK_BASED_YEAR, JulianFields.JULIAN_DAY, JulianFields.MODIFIED_JULIAN_DAY, JulianFields.RATA_DIE));
        FIELDS = fs.toArray(new TemporalField[0]);
        List<TemporalUnit> us = new ArrayList<>(List.of(ChronoUnit.values()));
        us.addAll(List.of(IsoFields.WEEK_BASED_YEARS, IsoFields.QUARTER_YEARS));
        UNITS = us.toArray(new TemporalUnit[0]);
    }
    static void fields(Temporal t, long[] values) {
        for (TemporalField f : FIELDS) {
            out.append(t.isSupported(f)).append(' ');
            if (!t.isSupported(f)) continue;
            out.append(t.getLong(f)).append(' ').append(t.range(f)).append(' ');
            for (long v : values) {
                if (f == ChronoField.DAY_OF_MONTH && v > 28 || f == ChronoField.DAY_OF_YEAR && v > 365 || f == IsoFields.DAY_OF_QUARTER && v > 90) continue;
                if (f.range().isValidValue(v)) out.append(t.with(f, v)).append(' ');
            }
        }
        say("");
    }
    static void units(Temporal t, long[] amounts) {
        for (TemporalUnit u : UNITS) {
            out.append(t.isSupported(u)).append(' ');
            // LocalDateTime of the JDK takes 256 half days for 1 day instead of 128 (docs/issues.md #452)
            if (t.isSupported(u)) for (long n : amounts) if (u != ChronoUnit.ERAS && (u != ChronoUnit.HALF_DAYS || n > -256 && n < 256)) out.append(t.plus(n, u)).append(' ').append(t.minus(n, u)).append(' ');
        }
        say("");
    }

    public static void main(String[] args) {
        LocalDate[] ds = {LocalDate.of(1970, 1, 1), LocalDate.of(1969, 12, 31), LocalDate.of(2024, 2, 29), LocalDate.of(2026, 1, 31), LocalDate.of(2026, 12, 22), LocalDate.of(2027, 1, 1), LocalDate.of(2020, 12, 31), LocalDate.of(2000, 3, 31), LocalDate.of(1900, 2, 28), LocalDate.of(0, 1, 1), LocalDate.of(-1, 12, 31), LocalDate.of(-4, 2, 29), LocalDate.of(1, 1, 1), LocalDate.of(9999, 12, 31), LocalDate.of(12026, 5, 5), LocalDate.of(-12026, 8, 8)};
        LocalTime[] ts = {LocalTime.MIDNIGHT, LocalTime.NOON, LocalTime.of(9, 30), LocalTime.of(12, 34, 56, 789012345), LocalTime.of(23, 59, 59, 999999999), LocalTime.of(0, 0, 0, 1), LocalTime.of(13, 0, 5, 250000000), LocalTime.of(1, 2, 3, 4000)};
        for (TemporalField f : FIELDS) out.append(f.range()).append(' ');
        say("");
        for (ChronoField f : ChronoField.values()) out.append(f.getBaseUnit().getDuration()).append(' ').append(f.getRangeUnit().getDuration()).append(' ').append(f.isDateBased()).append(' ').append(f.isTimeBased()).append(' ');
        say("");
        // days of 28 years, which has every kind of year, and around the centuries
        for (int from : new int[] {2000, 1896, -8}) {
            LocalDate d = LocalDate.of(from, 1, 1);
            for (int i = 0; i < (from == 2000 ? 10228 : 3300); i += 19, d = d.plusDays(19))
                say(d, d.toEpochDay(), d.getDayOfYear(), d.getDayOfWeek().getValue(), d.get(IsoFields.WEEK_BASED_YEAR), d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR), d.get(IsoFields.DAY_OF_QUARTER), d.lengthOfMonth(), d.lengthOfYear(), LocalDate.ofYearDay(d.getYear(), d.getDayOfYear()), LocalDate.ofEpochDay(d.toEpochDay()));
        }
        long[] values = {0, 1, 2, 4, 5, 7, 12, 24, 28, 52, 53, 59, 90, 365, 1234, 86399, -5, -12345, 2460000};
        long[] amounts = {0, 1, -1, 2, 13, -25, 1000};
        for (LocalDate d : ds) {
            fields(d, values);
            units(d, amounts);
            say(d.withYear(2023), d.withMonth(2), d.withMonth(6), d.withDayOfMonth(28), d.withDayOfYear(60), d.isLeapYear(), d.getMonth().getValue(), d.atStartOfDay(), d.plusYears(1), d.plusMonths(1), d.plusWeeks(1), d.minusYears(1), d.minusMonths(1), d.minusWeeks(1), d.minusDays(1), d.plus(Period.of(1, 1, 1)), d.minus(Period.of(1, 1, 1)), d.plus(Period.of(-1, 14, -40)));
            say(d.with(TemporalAdjusters.firstDayOfMonth()), d.with(TemporalAdjusters.lastDayOfMonth()), d.with(TemporalAdjusters.firstDayOfNextMonth()), d.with(TemporalAdjusters.firstDayOfYear()), d.with(TemporalAdjusters.lastDayOfYear()), d.with(TemporalAdjusters.firstDayOfNextYear()));
            for (DayOfWeek w : DayOfWeek.values()) {
                out.append(d.with(TemporalAdjusters.next(w))).append(' ').append(d.with(TemporalAdjusters.nextOrSame(w))).append(' ').append(d.with(TemporalAdjusters.previous(w))).append(' ').append(d.with(TemporalAdjusters.previousOrSame(w))).append(' ').append(d.with(TemporalAdjusters.firstInMonth(w))).append(' ').append(d.with(TemporalAdjusters.lastInMonth(w))).append(' ');
                for (int n = -6; n < 7; n++) out.append(d.with(TemporalAdjusters.dayOfWeekInMonth(n, w))).append(' ');
                say("");
            }
            for (LocalDate e : ds) {
                say(d.until(e), Period.between(e, d), Integer.signum(d.compareTo(e)));
                for (TemporalUnit u : UNITS) if (d.isSupported(u)) out.append(d.until(e, u)).append(' ');
                say("");
            }
        }
        String[] steps = {"P1D", "P2D", "P7D", "P1M", "P1M1D", "P5M", "P1Y"};
        for (String p : steps) {
            Period s = Period.parse(p);
            LocalDate a = LocalDate.of(2024, 1, 31), b = LocalDate.of(2025, 3, 1);
            a.datesUntil(b, s).limit(40).forEach(x -> out.append(x).append(' '));
            b.datesUntil(a, s.negated()).limit(40).forEach(x -> out.append(x).append(' '));
            say(a.datesUntil(b, s).count(), b.datesUntil(a, s.negated()).count(), a.datesUntil(a, s).count());
        }
        for (LocalTime t : ts) {
            fields(t, values);
            units(t, amounts);
            units(t, new long[] {Long.MAX_VALUE, Long.MIN_VALUE, 86400000000001L});
            for (ChronoUnit u : ChronoUnit.values()) if (u.compareTo(ChronoUnit.DAYS) <= 0) out.append(t.truncatedTo(u)).append(' ');
            say(t.toSecondOfDay(), t.toNanoOfDay(), LocalTime.ofNanoOfDay(t.toNanoOfDay()), LocalTime.ofSecondOfDay(t.toSecondOfDay()), t.withHour(3), t.withMinute(3), t.withSecond(3), t.withNano(3), t.atDate(ds[2]));
            for (long n : new long[] {1, -1, 25, 100000, Long.MAX_VALUE, Long.MIN_VALUE}) out.append(t.plusHours(n)).append(' ').append(t.minusHours(n)).append(' ').append(t.plusMinutes(n)).append(' ').append(t.minusMinutes(n)).append(' ').append(t.plusSeconds(n)).append(' ').append(t.minusSeconds(n)).append(' ').append(t.plusNanos(n)).append(' ').append(t.minusNanos(n)).append(' ');
            say(t.plus(Duration.ofSeconds(-100000, 7)), t.minus(Duration.ofSeconds(-100000, 7)), t.plus(Duration.ofSeconds(Long.MIN_VALUE)), t.minus(Duration.ofSeconds(Long.MIN_VALUE)));
            for (LocalTime v : ts) {
                out.append(Duration.between(t, v)).append(' ').append(Integer.signum(t.compareTo(v))).append(' ');
                for (TemporalUnit u : UNITS) if (t.isSupported(u)) out.append(t.until(v, u)).append(' ');
            }
            say("");
        }
        List<LocalDateTime> ls = new ArrayList<>();
        for (int i = 0; i < ds.length; i += 3) { ls.add(ds[i].atTime(ts[i % ts.length])); ls.add(ds[i].atTime(ts[(i * 3 + 1) % ts.length])); }
        for (LocalDateTime l : ls) {
            fields(l, values);
            units(l, amounts);
            for (ChronoUnit u : ChronoUnit.values()) if (u.compareTo(ChronoUnit.DAYS) <= 0) out.append(l.truncatedTo(u)).append(' ');
            say(l.withYear(2023), l.withMonth(2), l.withDayOfMonth(28), l.withDayOfYear(60), l.withHour(3), l.withMinute(3), l.withSecond(3), l.withNano(3), l.with(ds[2]), l.with(ts[3]), l.with(TemporalAdjusters.lastDayOfMonth()), l.getDayOfYear(), l.getDayOfWeek().getValue());
            say(l.plusYears(1), l.plusMonths(1), l.plusWeeks(1), l.plusDays(1), l.minusYears(1), l.minusMonths(1), l.minusWeeks(1), l.minusDays(1), l.plus(Period.of(1, 1, 1)), l.minus(Period.of(1, 1, 1)), l.plus(Duration.ofSeconds(-100000, 7)), l.minus(Duration.ofSeconds(-100000, 7)));
            for (long n : new long[] {1, -1, 25, -100000, 86400000000001L}) out.append(l.plusHours(n % 1000000)).append(' ').append(l.minusHours(n % 1000000)).append(' ').append(l.plusMinutes(n % 1000000)).append(' ').append(l.minusMinutes(n % 1000000)).append(' ').append(l.plusSeconds(n)).append(' ').append(l.minusSeconds(n)).append(' ').append(l.plusNanos(n)).append(' ').append(l.minusNanos(n)).append(' ');
            say(l.plusNanos(Long.MIN_VALUE), l.minusNanos(Long.MIN_VALUE));
            for (LocalDateTime m : ls) {
                out.append(Integer.signum(l.compareTo(m))).append(' ').append(Duration.between(l, m)).append(' ');
                for (TemporalUnit u : UNITS) if (l.isSupported(u) && (u != ChronoUnit.NANOS || Math.abs(l.getYear() - m.getYear()) < 200)) out.append(l.until(m, u)).append(' ');
                say("");
            }
        }
        List<Instant> is = new ArrayList<>();
        for (LocalDateTime l : ls) is.add(l.toInstant(ZoneOffset.UTC));
        for (long s : new long[] {0, 1, -1, -62167219201L, 253402300800L}) for (int n : new int[] {0, 1, 1000, 999999999, 250000000}) is.add(Instant.ofEpochSecond(s, n));
        for (Instant i : is) {
            fields(i, values);
            for (TemporalUnit u : UNITS) { out.append(i.isSupported(u)).append(' '); if (i.isSupported(u)) for (long n : amounts) if (u != ChronoUnit.HALF_DAYS || n > -256 && n < 256) out.append(i.plus(n, u)).append(' ').append(i.minus(n, u)).append(' '); }
            say("");
            for (ChronoUnit u : ChronoUnit.values()) if (u.compareTo(ChronoUnit.DAYS) <= 0) out.append(i.truncatedTo(u)).append(' ');
            say(i, i.getEpochSecond(), i.getNano(), i.toEpochMilli(), Instant.ofEpochMilli(i.toEpochMilli()), i.plusSeconds(7), i.plusMillis(-7), i.plusNanos(7), i.minusSeconds(7), i.minusMillis(-7), i.minusNanos(7), i.plus(Duration.ofSeconds(-100000, 7)), i.minus(Duration.ofSeconds(-100000, 7)), i.minusNanos(Long.MIN_VALUE));
            for (Instant j : is) {
                out.append(Integer.signum(i.compareTo(j))).append(' ').append(Duration.between(i, j)).append(' ');
                for (TemporalUnit u : UNITS) if (i.isSupported(u) && (u.getDuration().compareTo(Duration.ofMillis(1)) >= 0 || Duration.between(i, j).abs().toDays() < 90000)) out.append(i.until(j, u)).append(' ');
            }
            say("");
        }
        say(LocalDate.MIN, LocalDate.MAX, LocalDate.MIN.toEpochDay(), LocalDate.MAX.toEpochDay(), LocalTime.MIN, LocalTime.MAX, LocalDateTime.MIN, LocalDateTime.MAX, Instant.MIN, Instant.MAX, Instant.MIN.toString(), Instant.MAX.minusSeconds(1), LocalDate.MIN.get(IsoFields.WEEK_BASED_YEAR), LocalDate.MAX.get(IsoFields.WEEK_BASED_YEAR));
        String[] texts = {"2026-12-22", "2026-1-22", "26-01-01", "+2026-01-01", "+12026-01-01", "12026-01-01", "-0001-01-01", "-0000-01-01", "-1-01-01", "2026-13-01", "2026-02-30", "2025-02-29", "2026-00-10", "2026-04-31", "2026-01-32", "2026-01-00", "+1000000000-01-01", "+99999999999-01-01", "2026-12-22 ", "2026/12/22", "", "+", "-", "2026", "2026-", "2026-12", "2026-12-2", "2026-12-2x", "-999999999-01-01", "abcd-01-01", "202a-01-01", "+202a-01-01", "+12026", "2026-1a-01"};
        for (String t : texts) say("'" + t + "'", parsed(() -> LocalDate.parse(t)));
        String[] times = {"09:30", "9:30", "09:30:", "09:30:15", "09:30:15.", "09:30:15.1", "09:30:15.123456789", "09:30:15.1234567890", "09:30:15,5", "24:00", "23:60", "23:59:60", "09", "09:3", "09:30:1", "09:30:61x", "09:30:61", "", ":", "0930", "09:30:15.x", "09:30:1x", "-9:30", "09:30.5"};
        for (String t : times) say("'" + t + "'", parsed(() -> LocalTime.parse(t)));
        String[] both = {"2026-12-22T09:30", "2026-12-22t09:30:01", "2026-12-22 09:30", "2026-02-30T25:00", "2026-12-22T24:00", "2026-12-22T", "2026-12-22", "2026-12-22T9:30", "2026-12-22T09:30Z", "+12026-12-22T09:30:15.5", "2026-12-22T09:30:60.5"};
        for (String t : both) say("'" + t + "'", parsed(() -> LocalDateTime.parse(t)));
        System.out.print(out);
    }
    static String parsed(java.util.concurrent.Callable<Object> c) { try { return "" + c.call(); } catch (Exception e) { return e.getMessage(); } }
}
