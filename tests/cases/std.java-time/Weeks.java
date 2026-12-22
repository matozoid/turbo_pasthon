// The answers of the JDK for Weeks.pst: `java Weeks.java > weeks.txt`.
import java.time.*;
import java.time.temporal.*;
import java.util.*;

class Weeks {
    static StringBuilder out = new StringBuilder();
    static void field(TemporalField f) { out.append(f.getBaseUnit().toString().replace("Nanos", "Nanoseconds").replace("Micros", "Microseconds").replace("Millis", "Milliseconds")).append(' ').append(f.getRangeUnit()).append(' ').append(f.range()).append(' ').append(f.isDateBased()).append(' ').append(f.isTimeBased()).append('\n'); }

    public static void main(String[] args) {
        for (TemporalField f : ChronoField.values()) field(f);
        for (TemporalField f : List.of(IsoFields.DAY_OF_QUARTER, IsoFields.QUARTER_OF_YEAR, IsoFields.WEEK_OF_WEEK_BASED_YEAR, IsoFields.WEEK_BASED_YEAR, JulianFields.JULIAN_DAY, JulianFields.MODIFIED_JULIAN_DAY, JulianFields.RATA_DIE)) field(f);
        List<LocalDate> dates = new ArrayList<>();
        // a selection: with 15 years and each number of days in the first week the answers are the same, but 4.6 MB
        // the ends of the years, where weeks are of another one, and of a February
        for (int y : new int[] {-1, 2004, 2009, 2010, 2026}) {
            for (int d = -8; d < 9; d++) dates.add(LocalDate.of(y, 1, 1).plusDays(d));
            for (int d = -2; d < 3; d++) dates.add(LocalDate.of(y, 3, 1).plusDays(d));
        }
        dates.add(LocalDate.MIN.plusDays(40)); dates.add(LocalDate.MAX.minusDays(40)); // nearer to the end `range` throws
        for (DayOfWeek first : DayOfWeek.values()) for (int minimal = 1; minimal <= 7; minimal += 3) {
            WeekFields w = WeekFields.of(first, minimal);
            List<TemporalField> fields = List.of(w.dayOfWeek(), w.weekOfMonth(), w.weekOfYear(), w.weekOfWeekBasedYear(), w.weekBasedYear());
            out.append(w.getFirstDayOfWeek().getValue()).append(' ').append(w.getMinimalDaysInFirstWeek()).append(' ').append(w.equals(WeekFields.ISO)).append(' ').append(w.equals(WeekFields.SUNDAY_START)).append('\n');
            for (TemporalField f : fields) field(f);
            for (LocalDate d : dates) {
                out.append(d);
                boolean far = Math.abs(d.getYear()) > 9999;
                for (TemporalField f : fields) {
                    out.append(' ').append(d.getLong(f)).append(' ').append(d.range(f));
                    if (!far && f != w.weekBasedYear()) for (int v : new int[] {1, 4, 7, 53}) if (f.range().isValidValue(v)) out.append(' ').append(d.with(f, v));
                    if (!far && f == w.weekBasedYear()) for (int v : new int[] {-3, 0, 2009, 2015, 2020, 2027}) out.append(' ').append(d.with(f, v));
                }
                out.append('\n');
            }
        }
        WeekFields us = WeekFields.SUNDAY_START;
        LocalDateTime t = LocalDateTime.of(2027, 1, 1, 9, 30);
        Object[] xs = {t, t.atOffset(ZoneOffset.UTC), t.toLocalTime(), t.toLocalTime().atOffset(ZoneOffset.UTC), t.toInstant(ZoneOffset.UTC), Year.of(2027), YearMonth.of(2027, 1), MonthDay.of(1, 1)};
        for (Object x : xs) for (TemporalField f : List.of(us.dayOfWeek(), us.weekOfMonth(), us.weekOfYear(), us.weekOfWeekBasedYear(), us.weekBasedYear())) out.append(((TemporalAccessor) x).isSupported(f)).append(' ');
        // of a LocalDateTime the JDK gives a ClassCastException for `with` of the week-based year
        out.append(t.get(us.weekOfYear())).append(' ').append(t.toLocalDate().with(us.weekBasedYear(), 2020).atTime(t.toLocalTime())).append(' ').append(t.atOffset(ZoneOffset.UTC).with(us.dayOfWeek(), 1)).append('\n');
        System.out.print(out);
    }
}
