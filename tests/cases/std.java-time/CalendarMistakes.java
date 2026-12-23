// The JDK's messages for the calls of CalendarMistakes.pst: `java CalendarMistakes.java > calendarmistakes.txt`.
import java.time.*;
import java.time.chrono.*;
import java.time.temporal.*;
import java.util.concurrent.Callable;
import static java.time.temporal.ChronoField.*;

class CalendarMistakes {
    static final Chronology J = JapaneseChronology.INSTANCE, M = MinguoChronology.INSTANCE, T = ThaiBuddhistChronology.INSTANCE, H = HijrahChronology.INSTANCE;
    static int n = 0;
    static void t(Callable<Object> c) {
        n++;
        try { System.out.println(n + " gives " + c.call()); } catch (Exception e) { System.out.println(n + " " + e.getMessage()); }
    }

    public static void main(String[] args) {
        t(() -> HijrahDate.of(1299, 1, 1));
        t(() -> HijrahDate.of(1445, 13, 1));
        t(() -> HijrahDate.of(1445, 0, 1));
        t(() -> HijrahDate.of(1445, 1, 31));
        t(() -> HijrahDate.of(1445, 5, 30));
        t(() -> HijrahDate.of(1445, 2, 0));
        t(() -> H.dateYearDay(1445, 356));
        t(() -> H.dateEpochDay(-31827));
        t(() -> H.dateEpochDay(1000000));
        t(() -> H.eraOf(0));
        t(() -> HijrahDate.of(1445, 2, 1).plus(3, ChronoUnit.CENTURIES));
        t(() -> HijrahDate.of(1445, 2, 1).plus(3, ChronoUnit.HOURS));
        t(() -> HijrahDate.of(1445, 2, 1).until(LocalDate.of(2024, 1, 1), ChronoUnit.HOURS));
        t(() -> HijrahDate.of(1445, 2, 1).plus(3, IsoFields.WEEK_BASED_YEARS));
        t(() -> HijrahDate.of(1445, 2, 1).with(ERA, 2));
        t(() -> HijrahDate.of(1445, 2, 1).with(YEAR, 1601));
        t(() -> HijrahDate.of(1445, 2, 1).with(DAY_OF_YEAR, 356));
        t(() -> HijrahDate.of(1445, 2, 1).with(MONTH_OF_YEAR, 13));
        t(() -> HijrahDate.of(1445, 2, 1).with(DAY_OF_MONTH, 31));
        t(() -> HijrahDate.of(1445, 2, 1).get(HOUR_OF_DAY));
        t(() -> HijrahDate.of(1445, 2, 1).with(HOUR_OF_DAY, 1));
        t(() -> HijrahDate.of(1445, 2, 1).range(HOUR_OF_DAY));
        t(() -> JapaneseDate.of(1872, 12, 31));
        t(() -> JapaneseDate.of(JapaneseEra.SHOWA, 64, 1, 8));
        t(() -> JapaneseDate.of(JapaneseEra.SHOWA, 0, 1, 8));
        t(() -> JapaneseDate.of(JapaneseEra.SHOWA, 65, 1, 8));
        t(() -> JapaneseDate.of(JapaneseEra.SHOWA, 3, 2, 30));
        t(() -> JapaneseDate.of(JapaneseEra.MEIJI, 1, 1, 8));
        t(() -> J.dateYearDay(JapaneseEra.SHOWA, 1, 8));
        t(() -> J.dateYearDay(JapaneseEra.SHOWA, 64, 8));
        t(() -> J.dateYearDay(JapaneseEra.SHOWA, 0, 8));
        t(() -> J.prolepticYear(JapaneseEra.SHOWA, 65));
        t(() -> J.prolepticYear(JapaneseEra.SHOWA, 0));
        t(() -> J.eraOf(4));
        t(() -> J.range(ALIGNED_WEEK_OF_YEAR));
        t(() -> JapaneseDate.of(2020, 1, 1).get(ALIGNED_WEEK_OF_YEAR));
        t(() -> JapaneseDate.of(2020, 1, 1).with(YEAR, 1872));
        t(() -> JapaneseDate.of(2020, 1, 1).with(ERA, 4));
        t(() -> JapaneseDate.of(1975, 1, 1).with(ERA, 2).with(YEAR_OF_ERA, 32));
        t(() -> M.eraOf(2));
        t(() -> M.date(999999999, 1, 1));
        t(() -> M.date(105, 2, 30));
        t(() -> M.date(105, 2, 32));
        t(() -> MinguoDate.of(105, 2, 1).with(YEAR, 999999999));
        t(() -> MinguoDate.of(105, 2, 1).with(MONTH_OF_YEAR, 0));
        t(() -> T.date(105, 13, 1));
        t(() -> T.eraOf(2));
        t(() -> T.prolepticYear(MinguoEra.ROC, 3));
        t(() -> T.period(1, 2, 3).plus(M.period(1, 2, 3)));
        t(() -> MinguoDate.of(105, 2, 1).plus(H.period(1, 2, 3)));
        t(() -> T.period(1, 2, 3).get(ChronoUnit.WEEKS));
    }
}
