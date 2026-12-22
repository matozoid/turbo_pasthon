// The answers of the JDK for Amounts.pst: `java Amounts.java > amounts.txt`.
import java.time.*;
import java.time.temporal.*;
import java.util.*;

class Amounts {
    static final long MAX = Long.MAX_VALUE, MIN = Long.MIN_VALUE;
    static StringBuilder out = new StringBuilder();
    static void say(Object... xs) { for (Object x : xs) out.append(x).append(' '); while (out.length() > 0 && out.charAt(out.length() - 1) == ' ') out.setLength(out.length() - 1); out.append('\n'); }
    static String parsed(boolean d, String s) {
        try { return d ? Duration.parse(s).toString() : Period.parse(s).toString(); } catch (java.time.format.DateTimeParseException e) { return e.getMessage(); }
        catch (ArithmeticException e) { return "Text cannot be parsed to a Period"; }  // which Java lets out; a text gives an Err here
    }
    static String part(java.util.concurrent.Callable<Object> c) { try { return "" + c.call(); } catch (Exception e) { return "!"; } }

    public static void main(String[] args) {
        long[] secs = {0, 1, 2, 59, 60, 61, 3599, 3600, 86399, 86400, 90061, 1234567, 999999999, 1000000000, 7000000001L, -1, -2, -59, -60, -61, -3600, -86400, -90061, -1000000001};
        int[] nanos = {0, 1, 999, 1000, 500000000, 999000000, 999999999};
        List<Duration> ds = new ArrayList<>();
        for (long s : secs) for (int n : nanos) ds.add(Duration.ofSeconds(s, n));
        for (Duration d : ds) {
            say(d, d.getSeconds(), d.getNano(), d.toDays(), d.toHours(), d.toMinutes(), d.toSeconds(), d.toMillis(), d.toNanos());
            say(d.toDaysPart(), d.toHoursPart(), d.toMinutesPart(), d.toSecondsPart(), d.toMillisPart(), d.toNanosPart());
            say(d.isZero(), d.isPositive(), d.isNegative(), d.negated(), d.abs());
            for (ChronoUnit u : ChronoUnit.values()) if (u.compareTo(ChronoUnit.DAYS) <= 0) out.append(d.truncatedTo(u)).append(' ');
            say("");
            for (long n : new long[] {0, 1, -1, 2, 3, -7, 1000, 1000000007}) out.append(d.multipliedBy(n)).append(' ');
            say("");
            for (long n : new long[] {1, -1, 2, 3, -7, 1000, 86400000000000L, MAX, MIN}) out.append(d.dividedBy(n)).append(' ');
            say("");
        }
        for (int i = 0; i < ds.size(); i++) for (int j = i % 17; j < ds.size(); j += 17) {
            Duration a = ds.get(i), b = ds.get(j);
            say(a.plus(b), a.minus(b), Integer.signum(a.compareTo(b)), b.isZero() ? "-" : a.dividedBy(b));
        }
        // the edges
        long[] edge = {MAX, MAX - 1, MAX / 2, MIN, MIN + 1, MIN / 2};
        for (long s : edge) for (int n : nanos) {
            Duration d = Duration.ofSeconds(s, n);
            say(d, d.toDays(), d.toHours(), d.toMinutes(), d.toHoursPart(), d.toSecondsPart());
            for (long k : new long[] {2, 3, -1, 1000, MAX, MIN, MIN + 1}) if (s != MIN || k != -1 || n > 0) out.append(d.dividedBy(k)).append(" ");
            say("");
            say(d.dividedBy(Duration.ofSeconds(1, 1)), d.dividedBy(Duration.ofSeconds(-86400)), d.dividedBy(Duration.ofSeconds(MIN)), d.dividedBy(Duration.ofSeconds(MAX, 999999999)));
        }
        for (long n : edge) say(Duration.ofNanos(n), Duration.ofMillis(n), Duration.ofNanos(n).toNanos(), Duration.ofMillis(n).toMillis(), Duration.ofSeconds(0, 1).multipliedBy(n), Duration.ofSeconds(-1, 999999999).multipliedBy(n), Duration.of(n, ChronoUnit.MICROS));
        for (ChronoUnit u : ChronoUnit.values()) {
            say(u.getDuration(), u.isDurationEstimated(), u.isDateBased(), u.isTimeBased());
            if (u.compareTo(ChronoUnit.DAYS) <= 0) for (long n : new long[] {0, 1, 3, -1, -3, 1000001, -1000001}) say(Duration.of(n, u), Duration.ofSeconds(5, 7).plus(n, u), Duration.ofSeconds(5, 7).minus(n, u));
        }
        String[] texts = {"", "P", "PT", "T", "PT0S", "PT1S", "PT12S", "PT+1S", "PT-1S", "-PT1S", "+PT1S", "-PT-1S", "--PT1S", "pt1s", "Pt1h2M3s", "PT1H2M3S", "PT1M1H", "PT1S1S", "PT1H1H", "P1D", "P1DT", "P1DT1H", "P-1DT-1H", "P1DT-1H", "P1H", "PT1D", "P1D1D", "P1Y", "P1W",
            "PT0.1S", "PT-0.1S", "PT-1.1S", "PT1.123456789S", "PT1.1234567891S", "PT1.S", "PT1,5S", "PT.5S", "PT-.5S", "PT-0S", "PT-0.S", "PT1.5M", "PT1.5H", "PT+-1S", "PT1", "PT1.5", " PT1S", "PT1S ", "PT 1S", "PT1X", "PTS", "PTH", "PT001S", "-PT1.5S", "-PT-1.5S", "-PT-0.5S",
            "PT9223372036854775807S", "PT9223372036854775808S", "PT-9223372036854775808S", "-PT-9223372036854775808S", "PT-9223372036854775809S", "PT-9223372036854775808.1S", "PT9223372036854775807.9S", "-PT9223372036854775807.9S", "PT2562047788015215H30M7S", "PT2562047788015215H30M8S", "P106751991167300D", "P106751991167301D", "PT153722867280912930M7S", "PT99999999999999999999H", "PT-99999999999999999999.5S", "P\u0661D"};
        for (String t : texts) say("'" + t + "'", parsed(true, t));
        String[] periods = {"", "P", "P0D", "P0Y", "P1Y", "P1M", "P1W", "P1D", "P1Y2M3W4D", "P4D3W", "P2M1Y", "P1Y1Y", "-P1Y", "+P1Y", "-P-1Y", "P-1Y+2M", "p1y2m", "P-3W2D", "P3W-2D", "PT1S", "P1YT1H", "P1", "PY", "P1.5Y", "P2147483647Y", "P2147483648Y", "P-2147483648Y", "-P-2147483648Y", "-P-2147483647Y", "P306783378W", "P306783379W", "P306783378W1D", "P306783378W2D", "P-306783378W-2D", "P-306783378W-3D", " P1D", "P1D ", "P--1D", "P+-1D", "P99999999999999999999D", "-P306783378W1D"};
        for (String t : periods) say("'" + t + "'", parsed(false, t));
        int[] ns = {0, 1, 11, 12, 13, 25, -1, -11, -12, -13, -25};
        for (int y : ns) for (int m : ns) for (int dd : new int[] {0, 1, -1, 45}) {
            Period p = Period.of(y, m, dd);
            say(p, p.normalized(), p.negated(), p.multipliedBy(3), p.toTotalMonths(), p.isZero(), p.isNegative(), p.plus(Period.of(1, 2, 3)), p.minus(Period.of(1, 2, 3)), p.plusYears(5).plusMonths(-6).plusDays(7), p.minusYears(5).minusMonths(-6).minusDays(7), p.withYears(8).withMonths(9).withDays(10));
        }
        for (int n = -5; n < 6; n++) say(Period.ofYears(n), Period.ofMonths(n), Period.ofWeeks(n), Period.ofDays(n));
        for (Month m : Month.values()) {
            say(m.getValue(), m.length(false), m.length(true), m.minLength(), m.maxLength(), m.firstDayOfYear(false), m.firstDayOfYear(true), m.firstMonthOfQuarter().getValue());
            for (long n : new long[] {0, 1, 11, 12, 13, -1, -11, -12, -13, 1000, -1000, MAX, MIN}) out.append(m.plus(n).getValue()).append(' ').append(m.minus(n).getValue()).append(' ');
            say("");
        }
        for (DayOfWeek d : DayOfWeek.values()) {
            say(d.getValue());
            for (long n : new long[] {0, 1, 6, 7, 8, -1, -6, -7, -8, 1000, -1000, MAX, MIN}) out.append(d.plus(n).getValue()).append(' ').append(d.minus(n).getValue()).append(' ');
            say("");
        }
        long[][] rs = {{1, 1, 28, 31}, {0, 0, 23, 23}, {-5, 1, 6, 9}, {0, 0, 0, 0}, {MIN, MIN, MAX, MAX}, {1, 1, 1, 2147483648L}};
        for (long[] r : rs) {
            ValueRange v = ValueRange.of(r[0], r[1], r[2], r[3]);
            say(v, v.isFixed(), v.isIntValue(), v.getMinimum(), v.getLargestMinimum(), v.getSmallestMaximum(), v.getMaximum());
            for (long n = -6; n < 34; n++) out.append(v.isValidValue(n)).append(' ');
            say("");
        }
        System.out.print(out);
    }
}
