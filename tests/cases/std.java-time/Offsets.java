// The answers of the JDK for Offsets.pst: `java Offsets.java > offsets.txt`.
import java.time.*;
import java.time.temporal.*;
import java.util.*;

class Offsets {
    static StringBuilder out = new StringBuilder();
    static void say(Object... xs) { for (Object x : xs) out.append(x).append(' '); while (out.length() > 0 && out.charAt(out.length() - 1) == ' ') out.setLength(out.length() - 1); out.append('\n'); }
    static final List<TemporalField> FIELDS = new ArrayList<>(List.of(ChronoField.values()));
    static final List<TemporalUnit> UNITS = new ArrayList<>(List.of(ChronoUnit.values()));
    static {
        FIELDS.addAll(List.of(IsoFields.DAY_OF_QUARTER, IsoFields.QUARTER_OF_YEAR, IsoFields.WEEK_OF_WEEK_BASED_YEAR, IsoFields.WEEK_BASED_YEAR, JulianFields.JULIAN_DAY, JulianFields.MODIFIED_JULIAN_DAY, JulianFields.RATA_DIE));
        UNITS.addAll(List.of(IsoFields.WEEK_BASED_YEARS, IsoFields.QUARTER_YEARS));
    }
    static void fields(TemporalAccessor t, long[] values) {
        for (TemporalField f : FIELDS) {
            out.append(t.isSupported(f)).append(' ');
            if (!t.isSupported(f)) continue;
            out.append(t.getLong(f)).append(' ').append(t.range(f)).append(' ');
            if (t instanceof Temporal u) for (long v : values) {
                if (f == ChronoField.DAY_OF_MONTH && v > 28 || f == ChronoField.DAY_OF_YEAR && v > 365 || f == IsoFields.DAY_OF_QUARTER && v > 90) continue;
                if (f.range().isValidValue(v)) out.append(u.with(f, v)).append(' ');
            }
        }
        say("");
    }
    static void units(Temporal t, List<? extends Temporal> others) {
        for (TemporalUnit u : UNITS) {
            out.append(t.isSupported(u)).append(' ');
            if (!t.isSupported(u)) continue;
            if (u != ChronoUnit.ERAS) for (long n : new long[] {0, 1, -1, 13, -25}) out.append(t.plus(n, u)).append(' ').append(t.minus(n, u)).append(' ');
            for (Temporal o : others) if (u != ChronoUnit.NANOS || t instanceof OffsetTime) out.append(t.until(o, u)).append(' ');
        }
        say("");
    }
    static String parsed(java.util.concurrent.Callable<Object> c) { try { return "" + c.call(); } catch (Exception e) { return e.getMessage(); } }
    // without the reason, which for these is a dump of what the JDK had read
    static String cut(String s) { int i = s.indexOf(" parsed: "); return i < 0 ? s : s.substring(0, i + 7); }

    public static void main(String[] args) {
        int[] secs = {0, 3600, -3600, 5400, -12600, 20700, 64800, -64800, 1, -1, 5415, -5415, 59, -60};
        List<ZoneOffset> os = new ArrayList<>();
        for (int s : secs) os.add(ZoneOffset.ofTotalSeconds(s));
        for (ZoneOffset o : os) { out.append(o).append(' ').append(o.getId()).append(' ').append(o.getTotalSeconds()).append(' '); for (ZoneOffset p : os) out.append(Integer.signum(o.compareTo(p))).append(' '); say(""); }
        say(ZoneOffset.ofHours(-3), ZoneOffset.ofHoursMinutes(5, 45), ZoneOffset.ofHoursMinutes(0, -30), ZoneOffset.ofHoursMinutesSeconds(-1, -2, -3), ZoneOffset.MIN, ZoneOffset.MAX, ZoneOffset.UTC);
        LocalDateTime[] ls = {LocalDateTime.of(1970, 1, 1, 0, 0), LocalDateTime.of(2024, 2, 29, 23, 30, 15), LocalDateTime.of(2026, 12, 31, 12, 0, 0, 5000000), LocalDateTime.of(0, 1, 1, 0, 0, 0, 1), LocalDateTime.of(-5, 7, 8, 9, 10), LocalDateTime.of(12026, 5, 5, 23, 59, 59, 999999999)};
        List<OffsetDateTime> ds = new ArrayList<>();
        List<OffsetTime> ts = new ArrayList<>();
        for (int i = 0; i < ls.length; i++) for (int j = i % 3; j < os.size(); j += 3) { ds.add(ls[i].atOffset(os.get(j))); ts.add(ls[i].toLocalTime().atOffset(os.get(j))); }
        ds.add(OffsetDateTime.of(ls[0], ZoneOffset.ofHours(1))); ds.add(OffsetDateTime.of(ls[0].minusHours(1), ZoneOffset.UTC));
        ts.add(OffsetTime.of(12, 0, 0, 0, ZoneOffset.ofHours(1))); ts.add(OffsetTime.of(11, 0, 0, 0, ZoneOffset.UTC));
        long[] values = {0, 1, 2, 7, 12, 23, 53, 90, 365, 1234, 86399, -3600, 20700};
        Duration odd = Duration.ofSeconds(-100000, 7);
        Period one = Period.of(1, 1, 1);
        ZoneOffset z = ZoneOffset.ofHoursMinutes(5, 45);
        for (OffsetDateTime d : ds) {
            fields(d, values);
            units(d, ds.subList(0, 9));
            for (ChronoUnit u : ChronoUnit.values()) if (u.compareTo(ChronoUnit.DAYS) <= 0) out.append(d.truncatedTo(u)).append(' ');
            say(d, d.toInstant(), d.toEpochSecond(), d.getOffset(), d.toLocalDateTime(), d.toLocalDate(), d.toLocalTime(), d.toOffsetTime(), d.withOffsetSameLocal(z), d.withOffsetSameInstant(z), d.toInstant().atOffset(z), LocalDateTime.ofEpochSecond(d.toEpochSecond(), 7, z), d.toLocalDate().atTime(d.toOffsetTime()));
            say(d.getYear(), d.getMonthValue(), d.getMonth().getValue(), d.getDayOfMonth(), d.getDayOfYear(), d.getDayOfWeek().getValue(), d.getHour(), d.getMinute(), d.getSecond(), d.getNano());
            say(d.withYear(2023), d.withMonth(2), d.withDayOfMonth(28), d.withDayOfYear(60), d.withHour(3), d.withMinute(3), d.withSecond(3), d.withNano(3), d.with(LocalDate.of(2000, 2, 3)), d.with(LocalTime.NOON), d.with(TemporalAdjusters.lastDayOfMonth()));
            say(d.plusYears(1), d.plusMonths(1), d.plusWeeks(1), d.plusDays(1), d.plusHours(1), d.plusMinutes(1), d.plusSeconds(1), d.plusNanos(1), d.minusYears(1), d.minusMonths(1), d.minusWeeks(1), d.minusDays(1), d.minusHours(1), d.minusMinutes(1), d.minusSeconds(1), d.minusNanos(1), d.plus(odd), d.minus(odd), d.plus(one), d.minus(one));
            for (OffsetDateTime e : ds) out.append(Integer.signum(d.compareTo(e))).append(' ').append(d.isBefore(e)).append(' ').append(d.isAfter(e)).append(' ').append(d.isEqual(e)).append(' ').append(d.equals(e)).append(' ').append(Duration.between(d, e)).append(' ');
            say("");
        }
        for (OffsetTime t : ts) {
            fields(t, values);
            units(t, ts);
            for (ChronoUnit u : ChronoUnit.values()) if (u.compareTo(ChronoUnit.DAYS) <= 0) out.append(t.truncatedTo(u)).append(' ');
            say(t, t.getOffset(), t.toLocalTime(), t.withOffsetSameLocal(z), t.withOffsetSameInstant(z), t.atDate(LocalDate.of(2000, 2, 3)), t.toEpochSecond(LocalDate.of(2000, 2, 3)), t.getHour(), t.getMinute(), t.getSecond(), t.getNano());
            say(t.withHour(3), t.withMinute(3), t.withSecond(3), t.withNano(3), t.with(LocalTime.NOON), t.plusHours(25), t.plusMinutes(1), t.plusSeconds(1), t.plusNanos(1), t.minusHours(25), t.minusMinutes(1), t.minusSeconds(1), t.minusNanos(1), t.plus(odd), t.minus(odd));
            for (OffsetTime e : ts) out.append(Integer.signum(t.compareTo(e))).append(' ').append(t.isBefore(e)).append(' ').append(t.isAfter(e)).append(' ').append(t.isEqual(e)).append(' ').append(t.equals(e)).append(' ').append(Duration.between(t, e)).append(' ');
            say("");
        }
        List<Year> ys = new ArrayList<>();
        for (int y : new int[] {2026, 2024, 1900, 2000, 1, 0, -1, -4, 12026, 999, -999999999, 999999999}) ys.add(Year.of(y));
        List<YearMonth> ms = new ArrayList<>();
        for (int i = 0; i < 10; i++) ms.add(YearMonth.of(ys.get(i).getValue(), i + 1)); ms.add(YearMonth.of(2024, 2)); ms.add(YearMonth.of(2026, 12));
        List<MonthDay> xs = List.of(MonthDay.of(1, 1), MonthDay.of(2, 29), MonthDay.of(2, 28), MonthDay.of(4, 30), MonthDay.of(12, 31), MonthDay.of(Month.JULY, 9));
        for (Year y : ys) {
            boolean far = Math.abs(y.getValue()) > 99999; // the other era would be beyond the range
            fields(y, far ? new long[0] : new long[] {0, 1, 1234});
            if (!far) units(y, ys);
            say(y, y.getValue(), y.isLeap(), y.length(), y.atDay(60), y.atMonth(2), y.atMonth(Month.MAY), far ? "" : y.plusYears(3), far ? "" : y.minusYears(3));
            for (MonthDay x : xs) out.append(y.isValidMonthDay(x)).append(' ').append(y.atMonthDay(x)).append(' ');
            for (Year e : ys) out.append(Integer.signum(y.compareTo(e))).append(' ');
            say("");
        }
        for (YearMonth m : ms) {
            fields(m, new long[] {0, 1, 2, 3, 12, 1234, -5});
            units(m, ms);
            say(m, m.getYear(), m.getMonthValue(), m.getMonth().getValue(), m.isLeapYear(), m.lengthOfMonth(), m.lengthOfYear(), m.isValidDay(0), m.isValidDay(29), m.isValidDay(31), m.isValidDay(32), m.atDay(28), m.atEndOfMonth(), m.withYear(2000), m.withMonth(5), m.plusMonths(20), m.plusYears(3), m.minusMonths(20), m.minusYears(3), m.plus(Period.of(1, 14, 0)), m.minus(Period.of(1, 14, 0)), m.plus(5, IsoFields.QUARTER_YEARS));
            for (YearMonth e : ms) out.append(Integer.signum(m.compareTo(e))).append(' ');
            say("");
        }
        for (MonthDay x : xs) {
            fields(x, new long[0]);
            say(x, x.getMonthValue(), x.getMonth().getValue(), x.getDayOfMonth(), x.isValidYear(2024), x.isValidYear(2026), x.atYear(2024), x.atYear(2026), x.withMonth(2), x.with(Month.JUNE), x.withDayOfMonth(5));
            for (MonthDay e : xs) out.append(Integer.signum(x.compareTo(e))).append(' ');
            say("");
        }
        LocalDate l = LocalDate.of(2024, 2, 29);
        say(YearMonth.from(l), Year.from(l), MonthDay.from(l), OffsetDateTime.MIN, OffsetDateTime.MAX, OffsetTime.MIN, OffsetTime.MAX, l.toEpochSecond(LocalTime.NOON, z), LocalTime.NOON.toEpochSecond(l, z));
        for (String s : new String[] {"Z", "z", "+1", "+01", "+0130", "+01:30", "+01:30:15", "+013015", "-18:00", "+18:01", "+19", "-00:00", "+1:30", "+01:60", "+01:3", "01:00", "", "+01:30:60", "-01:30:15", "+0", "-1", "+aa", "x01", "+01x30", "+01:30x15", "+01x30:15", "-18:00:01", "-0030", "12345678"}) say("'" + s + "'", parsed(() -> ZoneOffset.of(s)));
        for (String s : new String[] {"2026", "26", "2", "+2026", "+12026", "12026", "-0001", "-1", "2026 ", "", "+", "-", "+1000000000", "1000000000", "abc", "-0", "0", "+0", "00002026", "99999999999", "20x", "+-5"}) say("'" + s + "'", parsed(() -> Year.parse(s)));
        for (String s : new String[] {"2026-12", "2026-13", "2026-1", "+12026-12", "12026-12", "-0001-01", "2026", "2026-00", "+1000000000-01", "2026-12-01", "", "2026/12", "+2026-12"}) say("'" + s + "'", cut(parsed(() -> YearMonth.parse(s))));
        for (String s : new String[] {"--12-22", "--02-29", "--02-30", "--13-01", "12-22", "--04-31", "--1-01", "--12-2", "--12-22x", "-12-22", "--", "", "--12", "--12/22", "--00-01", "--01-00", "--01-32"}) say("'" + s + "'", cut(parsed(() -> MonthDay.parse(s))));
        for (String o : new String[] {"Z", "z", "+01:00", "+01", "+0100", "+1", "+01:30:15", "+013015", "+01:30:1", "+19:00", "-18:00", "+18:00:01", "", "+", "-", "+01:", "+01:3", "+01:60", "+01:30:", "+01:30:60", "+01:30:61", "+60:00", "+61", "+99:00", "-00:00", "+1:30", "Zx", "+01:00 ", "[UTC]"}) {
            say("'" + o + "'", parsed(() -> OffsetDateTime.parse("2026-12-22T09:30" + o)), "|", cut(parsed(() -> OffsetTime.parse("09:30:15" + o))), "|", cut(parsed(() -> Instant.parse("2026-12-22T09:30:00" + o))));
        }
        for (String s : new String[] {"2026-02-30T09:30Z", "2026-12-22T24:00Z", "2026-12-22 09:30Z", "2026-12-22T09:30:15.5+01:00", "2026-12-22T09:30:15.+01:00", "2026-12-22T9:30Z", "", "2026-02-30T09:30+19:00"}) say("'" + s + "'", parsed(() -> OffsetDateTime.parse(s)));
        for (String s : new String[] {"24:00Z", "9:30Z", "09:30.5Z", "09:30:15.5Z", "09:30Z", ""}) say("'" + s + "'", cut(parsed(() -> OffsetTime.parse(s))));
        for (String s : new String[] {"2026-12-22T24:00:00Z", "2026-12-31T24:00:00+01:00", "2026-12-22T24:00:01Z", "2026-12-22T24:00:00.1Z", "2026-12-22T23:59:60Z", "2026-12-22T22:59:60Z", "2026-12-22T23:59:60.5Z", "2026-12-22T09:30:61Z", "2026-13-01T00:00:00Z", "2026-12-22T09:30Z", "+2026-12-22T09:30:00Z", "+1000000001-01-01T00:00:00Z", "+1000000000-02-29T00:00:00Z", "-1000000000-02-29T00:00:00Z", "+12026-01-01T00:00:00Z", "12026-01-01T00:00:00Z", "-1000000000-01-01T00:00:00Z", "-1000000000-01-01T00:00:00+01:00", "-0001-02-28T00:00:00Z", "-0004-02-29T00:00:00Z", "-0001-02-29T00:00:00Z", "2026-12-22T09:30:00.1234567891Z", "2026-12-22", "", "2026-02-30T00:00:00Zx", "2026-12-22t09:30:00,5Z"}) say("'" + s + "'", cut(parsed(() -> Instant.parse(s))));
        System.out.print(out);
    }
}
