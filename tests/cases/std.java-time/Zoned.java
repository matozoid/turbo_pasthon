// The answers of the JDK for Zoned.pst: `java Zoned.java > zoned.txt`. The zones are those of tzdata 2026f, as the files in zones/.
import java.time.*;
import java.time.temporal.*;
import java.time.zone.*;
import java.util.*;

class Zoned {
    static StringBuilder out = new StringBuilder();
    static void say(Object... xs) { for (Object x : xs) out.append(x).append(' '); out.setLength(out.length() - 1); out.append('\n'); }
    static String parsed(String s) { try { return "" + ZonedDateTime.parse(s); } catch (DateTimeException e) { return e.getMessage(); } }
    static String strict(LocalDateTime t, ZoneOffset o, ZoneId z) { try { return "" + ZonedDateTime.ofStrict(t, o, z); } catch (DateTimeException e) { return e.getMessage(); } }
    static String zone(String s) { try { return "" + ZoneId.of(s); } catch (DateTimeException e) { return e.getMessage(); } }

    public static void main(String[] args) {
        List<ZoneId> zones = new ArrayList<>();
        for (String s : new String[] {"Europe/Brussels", "Australia/Lord_Howe", "Asia/Gaza", "America/Sao_Paulo", "Africa/Casablanca", "Etc/GMT-2", "UTC", "GMT+01:30", "Z"}) zones.add(ZoneId.of(s));
        ZoneId home = zones.get(0);
        long[] seconds = {-5000000000L, 100000000, 819900000L, 1780000000L, 7000000000L};
        List<ZonedDateTime> some = new ArrayList<>();
        for (ZoneId z : zones) {
            ZoneRules r = z.getRules();
            say(z, z.normalized(), r, r.isFixedOffset());
            Set<LocalDateTime> locals = new TreeSet<>();
            for (long s : seconds) {
                Instant i = Instant.ofEpochSecond(s, 5000000);
                say(i, i.atZone(z), LocalDateTime.ofInstant(i, z), LocalDate.ofInstant(i, z), LocalTime.ofInstant(i, z), OffsetDateTime.ofInstant(i, z), OffsetTime.ofInstant(i, z), r.getStandardOffset(i), r.getDaylightSavings(i), r.isDaylightSavings(i));
                locals.add(LocalDateTime.ofInstant(i, z));
                for (ZoneOffsetTransition t : new ZoneOffsetTransition[] {r.nextTransition(i), r.previousTransition(i)}) {
                    if (t == null) continue;
                    say(t, t.getInstant(), t.toEpochSecond(), t.getDateTimeBefore(), t.getDateTimeAfter(), t.getOffsetBefore(), t.getOffsetAfter(), t.getDuration(), t.isGap(), t.isOverlap(), t.isValidOffset(t.getOffsetAfter()));
                    LocalDateTime a = t.isGap() ? t.getDateTimeBefore() : t.getDateTimeAfter(), b = t.isGap() ? t.getDateTimeAfter() : t.getDateTimeBefore();
                    locals.addAll(List.of(a.minusNanos(1), a, a.plusMinutes(10), b.minusNanos(1), b, b.plusSeconds(1)));
                }
            }
            for (LocalDateTime l : locals) {
                ZoneOffset o = r.getOffset(l), early = ZoneOffset.ofHours(-18);
                ZoneOffset later = r.getTransition(l) == null ? o : r.getTransition(l).getOffsetAfter();
                String valid = ""; for (ZoneOffset v : r.getValidOffsets(l)) valid += v + ";";
                ZonedDateTime x = l.atZone(z), y = ZonedDateTime.ofLocal(l, z, later);
                say(l, o, valid, r.getTransition(l) != null, r.isValidOffset(l, later), x, y, x.equals(y), x.withLaterOffsetAtOverlap(), y.withEarlierOffsetAtOverlap(), l.atOffset(later).atZoneSimilarLocal(z), l.atOffset(later).atZoneSameInstant(z), strict(l, later, z), strict(l, early, z), l.toLocalDate().atStartOfDay(z));
                say(x.plusHours(1), x.minusHours(1), y.plusDays(1), y.minusDays(1), y.plusMonths(6), y.minusWeeks(3), y.plusYears(1), y.minusSeconds(1), y.plusMinutes(90), y.plusNanos(1), y.plus(Duration.ofDays(1)), y.minus(Period.ofDays(1)), y.plus(3, IsoFields.QUARTER_YEARS), y.minus(5, IsoFields.QUARTER_YEARS), y.plus(1, IsoFields.WEEK_BASED_YEARS), y.plus(1, ChronoUnit.HALF_DAYS), y.minus(1, ChronoUnit.DECADES));
                say(y.withHour(2), y.withMinute(30), y.withSecond(1), y.withNano(1), y.withDayOfMonth(26), y.withMonth(3), y.withYear(2024), y.withDayOfYear(85), y.truncatedTo(ChronoUnit.HOURS), y.truncatedTo(ChronoUnit.DAYS), y.with(LocalTime.of(2, 30)), y.with(LocalDate.of(2026, 3, 29)), y.with(l), y.with(OffsetDateTime.of(l, early)), y.with(Instant.EPOCH), y.with(later), y.with(early), y.with(Month.OCTOBER), y.with(DayOfWeek.SUNDAY), y.with(TemporalAdjusters.lastDayOfMonth()));
                say(y.with(ChronoField.INSTANT_SECONDS, 1), y.with(ChronoField.OFFSET_SECONDS, o.getTotalSeconds()), y.with(ChronoField.MINUTE_OF_DAY, 150), y.with(IsoFields.QUARTER_OF_YEAR, 1), y.get(ChronoField.OFFSET_SECONDS), y.getLong(ChronoField.INSTANT_SECONDS), y.get(ChronoField.HOUR_OF_DAY), y.range(ChronoField.DAY_OF_MONTH), y.toEpochSecond(), y.toInstant(), y.toOffsetDateTime(), y.withFixedOffsetZone(), y.withZoneSameInstant(home), y.withZoneSameLocal(home), y.toLocalDate(), y.toLocalTime(), y.getHour());
                if (some.size() < 25 && l.getSecond() % 7 == 0) some.add(y);
            }
        }
        for (ZonedDateTime a : some) for (ZonedDateTime b : some) say(Integer.signum(a.compareTo(b)), a.isBefore(b), a.isAfter(b), a.isEqual(b), a.equals(b), Duration.between(a, b), a.until(b, ChronoUnit.DAYS), a.until(b, ChronoUnit.MONTHS), a.until(b, ChronoUnit.HOURS), a.until(b, ChronoUnit.HALF_DAYS), a.until(b, IsoFields.QUARTER_YEARS), a.until(b, IsoFields.WEEK_BASED_YEARS));
        for (String s : new String[] {"Z", "z", "UTC", "GMT", "UT", "UTC+1", "UTC+01:00", "GMT-3", "UT+0", "UTC+0", "UTC+", "UTC+25", "A", "", "+01:00", "-3", "Eur ope", "../etc/passwd", "/etc/localtime", "1ab", "UTC01:00", "GMT+18:30"}) say("'" + s + "'", zone(s));
        for (String s : new String[] {"+02:00[Europe/Brussels]", "+01:00[Europe/Brussels]", "[Europe/Brussels]", "Z[UTC]", "Z", "+02:00", "+02:00[+02:00]", "+02:00[+01:00]", "+02:00[UTC+02:00]", "+02:00[UTC+01:00]", "+02:00[GMT+2]", "+02:00[europe/brussels]", "+02:00[Nowhere]", "+02:00[Europe/Brussels", "+02:00[]", "+02:00[Europe/Brussels]x", "z[Z]", "+02:00[z]", "+02:00[Etc/GMT-2]", "+02:00[UTC]", "+02", "", "+02:00 [Europe/Brussels]", "+02:00[UTC+0200]", "+02:00[UT+02]", "+02:00[Europe]", "+02:00[UTC+01:30:15]", "+02:00[+19:00]", "+19:00[Europe/Brussels]"}) say("'" + s + "'", parsed("2026-07-15T12:00" + s));
        for (String s : new String[] {"2026-03-29T02:30+01:00[Europe/Brussels]", "2026-03-29T02:30+02:00[Europe/Brussels]", "2026-10-25T02:30+02:00[Europe/Brussels]", "2026-10-25T02:30+01:00[Europe/Brussels]", "2026-10-25T02:30+05:00[Europe/Brussels]", "2026-02-30T00:00+01:00[Europe/Brussels]", "2026-07-15T24:00+02:00[Europe/Brussels]"}) say("'" + s + "'", parsed(s));
        for (ZoneId z : List.of(home, ZoneOffset.UTC)) for (long n : new long[] {-100, 1790000000L}) {
            Clock f = Clock.fixed(Instant.ofEpochSecond(n, 123456789), z);
            List<Clock> cs = new ArrayList<>(List.of(f, Clock.system(z), Clock.tickSeconds(z), Clock.tickMinutes(z)));
            for (Duration d : new Duration[] {Duration.ZERO, Duration.ofNanos(1), Duration.ofNanos(500000), Duration.ofMillis(1), Duration.ofMillis(1500), Duration.ofSeconds(1), Duration.ofMinutes(1), Duration.ofHours(1), Duration.ofDays(1)}) cs.add(Clock.tick(f, d));
            for (Duration d : new Duration[] {Duration.ZERO, Duration.ofNanos(-5), Duration.ofDays(400)}) cs.add(Clock.offset(f, d));
            for (Clock c : cs) {
                say(c, c.withZone(ZoneOffset.ofHours(-5)), c.getZone());
                if ((c + "").contains("SystemClock")) continue;
                if (!(c + "").contains("PT0.0005S")) say(c.millis());
                say(c.instant(), Instant.now(c), ZonedDateTime.now(c), OffsetDateTime.now(c), OffsetTime.now(c), LocalDateTime.now(c), LocalDate.now(c), LocalTime.now(c), Year.now(c), YearMonth.now(c), MonthDay.now(c));
            }
        }
        ZoneOffset one = ZoneOffset.ofHours(1), two = ZoneOffset.ofHours(2);
        for (ZoneOffsetTransitionRule.TimeDefinition d : ZoneOffsetTransitionRule.TimeDefinition.values()) for (int day : new int[] {-1, -8, 1, 25}) for (DayOfWeek w : new DayOfWeek[] {null, DayOfWeek.SUNDAY, DayOfWeek.THURSDAY}) for (boolean end : new boolean[] {false, true}) {
            ZoneOffsetTransitionRule r = ZoneOffsetTransitionRule.of(Month.MARCH, day, w, end ? LocalTime.MIDNIGHT : LocalTime.of(2, 0), end, d, one, day > 0 ? one : two, day > 0 ? two : one);
            say(("" + r).replace("MARCH", "March").replace("SUNDAY", "Sunday").replace("THURSDAY", "Thursday").replace("UTC", "Utc").replace("WALL", "Wall").replace("STANDARD", "Standard"), r.isMidnightEndOfDay(), r.createTransition(2024), r.createTransition(2026));
        }
        System.out.print(out);
        // the ends of the instants, where the rules have no year any more
        for (ZoneId z : zones) for (Instant i : new Instant[] {Instant.MAX, Instant.MAX.minusSeconds(86400L * 366), Instant.MAX.minusSeconds(86400L * 560), Instant.MIN})
            System.out.println(z + " " + i + " " + z.getRules().getOffset(i) + " " + z.getRules().nextTransition(i) + " " + z.getRules().previousTransition(i));
    }
}
