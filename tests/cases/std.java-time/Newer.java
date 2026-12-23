import java.time.*;
import java.time.format.*;
import java.time.temporal.*;
import java.util.*;
import java.util.concurrent.Callable;

// What java.time got after Java 21 (#453): `java Newer.java > newer.txt`, with Java 27.
public class Newer {
    static String of(Callable<?> c) {
        try { return "" + c.call(); } catch (Exception e) {
            // of an offset that there can't be, each says it in its own words
            String m = e.getMessage();
            return m.contains("parsed: ") || m.endsWith("index 0") ? "! out of range" : "! " + m;
        }
    }

    public static void main(String[] args) {
        String[] offsets = {"", "Z", "z", "+1", "+01", "+0100", "+01:00", "+010", "+01:0", "+01:00:30", "+010030", "+01:0030", "+0100:30", "+0130",
            "-00", "+00", "+19", "+18", "-18", "+1801", "+1:00", "+01:60", "+0160", "+010060", "+24", "+01x", "+0100x", "+01:00x", "+", "-", "+x", "+01Z", "+01:"};
        for (String o : offsets) {
            String s = "2026-12-22T09:30:00" + o;
            System.out.println(o + " | " + of(() -> Instant.parse(s)) + " | " + of(() -> OffsetDateTime.parse(s)) + " | "
                + of(() -> OffsetTime.parse("09:30:00" + o)) + " | " + of(() -> ZonedDateTime.parse(s)) + " | "
                + of(() -> ZonedDateTime.parse(s + "[Europe/Paris]")));
        }
        DateTimeFormatter[] fs = {DateTimeFormatter.ISO_OFFSET_DATE, DateTimeFormatter.ISO_DATE, DateTimeFormatter.ISO_OFFSET_TIME, DateTimeFormatter.ISO_TIME,
            DateTimeFormatter.ISO_OFFSET_DATE_TIME, DateTimeFormatter.ISO_ZONED_DATE_TIME, DateTimeFormatter.ISO_DATE_TIME, DateTimeFormatter.ISO_INSTANT,
            DateTimeFormatter.ISO_ORDINAL_DATE, DateTimeFormatter.ISO_WEEK_DATE, DateTimeFormatter.BASIC_ISO_DATE};
        String[] starts = {"2026-12-22", "2026-12-22", "09:30:00", "09:30:00", "2026-12-22T09:30:00", "2026-12-22T09:30:00", "2026-12-22T09:30:00",
            "2026-12-22T09:30:00", "2026-356", "2026-W52-2", "20261222"};
        for (int i = 0; i < fs.length; i++) {
            DateTimeFormatter f = fs[i];
            for (String o : offsets) {
                String s = starts[i] + o;
                System.out.println(i + " " + o + " | " + of(() -> {
                    TemporalAccessor t = f.parse(s);
                    ChronoField x = t.isSupported(ChronoField.OFFSET_SECONDS) ? ChronoField.OFFSET_SECONDS : ChronoField.INSTANT_SECONDS;
                    return t.isSupported(x) ? "" + t.getLong(x) : "none";
                }));
            }
        }
        int[] spaces = {0x20, 0xa0, 0x1680, 0x180e, 0x2000, 0x2009, 0x200a, 0x200b, 0x2028, 0x202f, 0x205f, 0x3000, 0x9, 0x5f};
        for (int a : spaces) for (int b : spaces) for (int lenient = 0; lenient < 2; lenient++) {
            var builder = new DateTimeFormatterBuilder();
            if (lenient == 1) builder.parseLenient();
            builder.appendPattern("h:mm").appendLiteral((char) a).appendPattern("a");
            var f = builder.toFormatter(Locale.US);
            System.out.println(a + " " + b + " " + lenient + " | " + of(() -> LocalTime.parse("2:05" + (char) b + "PM", f)));
        }
        for (String p : new String[] {"h:mm' 'a", "h:mm'  'a", "h:mm'x y'a"}) for (String s : new String[] {"2:05 PM", "2:05\u00a0PM", "2:05 \u00a0PM", "2:05x\u00a0yPM"}) {
            var f = new DateTimeFormatterBuilder().parseLenient().appendPattern(p).toFormatter(Locale.US);
            System.out.println(p + " | " + of(() -> LocalTime.parse(s, f)));
        }
        Duration[] ds = {Duration.MIN, Duration.MAX, Duration.ZERO, Duration.ofNanos(1), Duration.ofNanos(-1), Duration.ofDays(1), Duration.ofDays(-1),
            Duration.between(Instant.EPOCH, Instant.MAX), Duration.between(Instant.EPOCH, Instant.MIN), Duration.between(Instant.EPOCH, Instant.MAX).plusNanos(1),
            Duration.between(Instant.MIN, Instant.MAX), Duration.between(Instant.MAX, Instant.MIN), Duration.between(Instant.MIN, Instant.MAX).minusNanos(1)};
        Instant[] is = {Instant.MIN, Instant.MAX, Instant.EPOCH, Instant.MAX.minusNanos(1), Instant.MIN.plusNanos(1), Instant.ofEpochSecond(-5, 7), Instant.ofEpochSecond(86399, 999999999)};
        for (Duration d : ds) for (Instant i : is) System.out.println(d + " " + i.plusSaturating(d));
        System.out.println(ChronoField.INSTANT_SECONDS.range());
    }
}
