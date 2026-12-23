// What the JDK writes and reads of dates of other calendars: `java CalendarText.java > calendartext.txt`. Each row has the calendar, what is
// done, a pattern or a style, a date or a text, and the outcome; CalendarText.pst does the first four and gives the fifth. Left out is 24:00 with
// a date of another calendar, which Java 21 can't read (docs/java-time.md).
import java.time.*;
import java.time.chrono.*;
import java.time.format.*;
import java.time.temporal.*;
import java.util.*;
import java.util.function.Supplier;

class CalendarText {
    static void say(Chronology c, String kind, Object how, Object what, Supplier<String> outcome) {
        String o;
        try { o = outcome.get().replace("\u202f", " ").replaceAll("Paris,\\d", "Paris"); } catch (DateTimeException e) { o = "refused"; }
        System.out.println(c + "|" + kind + "|" + how + "|" + what + "|" + o);
    }
    static String parsed(TemporalAccessor p) {
        String s = p.toString();
        int end = s.indexOf('}');
        String[] fields = s.substring(1, end).split(", ");
        Arrays.sort(fields);
        return "{" + String.join(", ", fields) + s.substring(end);
    }
    static String name(Enum<?> e) { return e.name().charAt(0) + e.name().substring(1).toLowerCase(); }
    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        Chronology[] all = {JapaneseChronology.INSTANCE, MinguoChronology.INSTANCE, ThaiBuddhistChronology.INSTANCE, HijrahChronology.INSTANCE};
        LocalDate[] days = {LocalDate.of(1890, 3, 4), LocalDate.of(1989, 1, 7), LocalDate.of(1989, 1, 8), LocalDate.of(2024, 2, 29)};
        String[] letters = "G GGGG GGGGG y yy yyyy u uu uuuu M MM MMM MMMM MMMMM L LLL LLLL D d E EEEE Q QQQ q w W e Y YY YYYY F g".split(" ");
        for (Chronology c : all) {
            for (LocalDate d : days) {
                for (String p : letters) say(c, "write", p, d, () -> DateTimeFormatter.ofPattern(p).withChronology(c).format(d));
                for (String p : letters) say(c, "own", p, d, () -> DateTimeFormatter.ofPattern(p).format(c.date(d)));
                for (FormatStyle s : FormatStyle.values()) say(c, "localized", name(s), d, () -> DateTimeFormatter.ofLocalizedDate(s).withChronology(c).format(d));
                for (FormatStyle s : FormatStyle.values()) say(c, "localizedIso", name(s), d, () -> DateTimeFormatter.ofLocalizedDate(s).format(c.date(d)));
                for (String s : new String[] {"yMMMd", "GyMMMd", "yMd", "MMMEd", "GyMd"}) say(c, "template", s, d, () -> DateTimeFormatter.ofLocalizedPattern(s).withChronology(c).format(d));
            }
            LocalDate d = days[3];
            say(c, "id", "", d, () -> new DateTimeFormatterBuilder().appendChronologyId().toFormatter().format(c.date(d)));
            say(c, "name", "", d, () -> new DateTimeFormatterBuilder().appendChronologyText(TextStyle.FULL).toFormatter().format(c.date(d)));
            say(c, "iso", "", d, () -> DateTimeFormatter.ISO_LOCAL_DATE.withChronology(c).format(d) + " " + DateTimeFormatter.ISO_LOCAL_DATE.format(c.date(d)));
            say(c, "zoned", "y MM HH z", "2024-02-03T04:05:06+01:00[Europe/Paris]", () -> DateTimeFormatter.ofPattern("y MM HH z").withChronology(c).withZone(ZoneId.of("Asia/Tokyo")).format(ZonedDateTime.parse("2024-02-03T04:05:06+01:00[Europe/Paris]")));
            for (String s : new String[] {"Japanese", "japanese", "Minguo", "ThaiBuddhist", "Hijrah-umalqura", "ISO", "ISOx", "Hijrah", "xx", "Minguo Calendar", "roc"}) {
                say(c, "readId", "", s, () -> parsed(new DateTimeFormatterBuilder().appendChronologyId().toFormatter().withChronology(c).parse(s)));
                say(c, "readName", "", s, () -> parsed(new DateTimeFormatterBuilder().appendChronologyText(TextStyle.FULL).toFormatter().withChronology(c).parse(s)));
            }
            for (String p : new String[] {"yyyy-MM-dd ", "yy-MM-dd ", "uu-MM-dd ", "GGGG y-MM-dd "}) for (String s : new String[] {"0045-02-03 Minguo", "45-02-03 Minguo", "45-02-03 ThaiBuddhist", "Minguo 45-02-03 Minguo"})
                say(c, "readWithId", p, s, () -> parsed(new DateTimeFormatterBuilder().appendPattern(p).appendChronologyId().toFormatter().withChronology(c).parse(s)));
        }
        String[][] rows = {
        {"uuuu-MM-dd","2020-02-30","1989-01-07","1445-02-30","1445-05-30","0100-02-29","1872-01-01","1601-01-01","2024-13-01","2024-00-10","2024-02-00","2024-02-31","2024-02-32","1300-01-01","1299-12-29","1600-12-29","-0005-02-03","1445-14-40"},
            {"yyyy-MM-dd","0006-02-30","0001-04-30","0100-02-29","1445-05-30","0045-02-03","0000-02-03","1601-01-01"},
            {"G y-M-d","Showa 64-1-7","Showa 64-1-8","Heisei 1-1-7","Shōwa 64-1-7","Shōwa 64-1-8","Heisei 1-1-7","Heisei 1-1-8","Heisei 31-5-1","Heisei 32-5-1","Reiwa 1-4-30","Reiwa 1-5-1","Reiwa 6-2-30","Reiwa 0-2-3","Meiji 1-1-1","Meiji 6-1-1","Taishō 15-12-25","Taishō 15-13-25","Taishō 16-1-1","Minguo 113-2-30","Minguo 0-2-3","B.R.O.C. 1-2-3","B.R.O.C. 0-2-3","BE 2567-2-30","BC 1-2-3","AH 1445-5-30","AH 1601-5-3","AH 1445-13-3"},
            {"G y-D","Shōwa 64-7","Shōwa 64-8","Shōwa 1-7","Shōwa 1-8","Heisei 1-1","Heisei 1-358","Heisei 1-359","Reiwa 1-245","Reiwa 1-246","Reiwa 6-366","Reiwa 7-366","Minguo 113-366","Minguo 112-366","BE 2567-366","AH 1445-354","AH 1445-355","AH 1446-355"},
            {"y-D","1-1","6-366","113-366","2567-366","1445-354","1445-355"},{"u-D","2024-366","2023-366","1445-355","112-366","113-366"},
            {"y","6","113","2567","1445"},{"G y","Heisei 6","Minguo 113","BE 2567","AH 1445"},{"G","Heisei","Minguo","BE","AH"},{"y M","6 2","113 2","2567 2","1445 2"},{"G M d","Heisei 2 3","Minguo 2 3"},{"u y M d","2024 6 2 3","2023 6 2 3","113 113 2 3","113 112 2 3"},{"u G y M d","2024 Reiwa 6 2 3","2023 Reiwa 6 2 3","113 Minguo 113 2 3"},{"u G M d","2024 Reiwa 2 3","2024 Heisei 2 3","113 B.R.O.C. 2 3"},
            {"u-M F e","2024-2 3 3","1445-2 3 3","2024-2 5 7"},{"u-M W e","2024-2 3 3","1445-2 3 3","113-2 5 7","113-2 6 7"},{"Y-w-e","2024-3-3","1445-3-3","113-53-7","1445-51-7","1445-50-7"},{"u Q M d","2024 1 2 3","113 1 2 3","1445 1 2 3"},{"E u-M-d","Mon 2024-2-29","Thu 2024-2-29","Thu 113-2-29","Thu 1445-8-19"},{"g","60369","11000"},{"yy-M-d","6-2-3","45-2-3","67-2-3","06-2-3"},{"uu-M-d","24-2-3","13-2-3","45-2-3","67-2-3"},{"MMMM d, u","February 3, 2024","Shaʻban 19, 1445","February 3, 113"},{"MMM d u","Sha. 19 1445","Feb 3 113"},
            {"uuuu-MM-dd HH:mm z","0113-02-29 10:00 CET"},{"u-MM-dd D","2024-02-29 60","113-02-29 61","1445-08-19 226"},{"u-MM-dd HH","1600-12-29 23"}
        };
        for (String[] r : rows) for (int i = 1; i < r.length; i++) for (Chronology c : all) for (ResolverStyle s : ResolverStyle.values()) {
            String text = r[i];
            say(c, name(s), r[0], text, () -> parsed(DateTimeFormatter.ofPattern(r[0]).withChronology(c).withResolverStyle(s).parse(text)));
        }
    }
}
