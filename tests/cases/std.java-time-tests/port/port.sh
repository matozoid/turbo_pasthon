#!/bin/sh
# Writes the tests in this case and in std.java-time-mistakes anew: `./port.sh BACKPORT`, a checkout of ThreeTen-Backport. Needs Java 21.
set -e
cd "$(dirname "$0")"
out=$(mktemp -d)
java --add-exports jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED Port.java "$1/src" stub ../../../../std/Time.pst:../../../../std/Clock.pst:../../../../std/TimeFormat.pst "$out" \
    TestDuration TestPeriod TestInstant TestLocalDate TestLocalTime TestLocalDateTime TestOffsetDateTime TestOffsetDateTime_instants \
    TestOffsetTime TestZoneOffset TestMonth TestDayOfWeek temporal/TestYear temporal/TestYearMonth temporal/TestMonthDay \
    temporal/TestTemporalAdjusters temporal/TestIsoFields temporal/TestJulianFields temporal/TestValueRange temporal/TestChronoUnit \
    temporal/TestChronoField TestZonedDateTime TestZoneId TestClock_Fixed TestClock_Offset TestClock_System TestClock_Tick \
    zone/TestFixedZoneRules zone/TestStandardZoneRules zone/TestZoneOffsetTransition zone/TestZoneOffsetTransitionRule \
    format/TestDateTimeFormatterBuilder format/TestDateTimeFormatter format/TestDateTimeFormatters format/TestDateTimeParsing \
    format/TestDateTimeTextPrinting format/TestDecimalStyle
# the tests of inner classes: written by hand in parsers.pst, with the rows that the backport's own providers give
rows=$(mktemp -d)
javac -nowarn -parameters -proc:none -d "$rows" -sourcepath "$1/src/main/java:$1/src/test/java:stub" "$1"/src/test/java/org/threeten/bp/format/*.java \
    "$1/src/main/java/org/threeten/bp/zone/TzdbZoneRulesProvider.java" Rows.java
java -cp "$rows:$1/src/main/resources" Rows "$out/JdkParsers.pst"
rm -r "$rows"
../../../../build/pst fmt "$out" -r > /dev/null
# JdkCalendars.pst is translated by hand, so it stays
find .. -maxdepth 1 -name 'Jdk*.pst' ! -name JdkCalendars.pst -delete
rm -f ../../std.java-time-mistakes/Jdk*.pst
mv "$out"/*Mistakes.pst ../../std.java-time-mistakes/
mv "$out"/*.pst ..
mv "$out/skipped.txt" .
rmdir "$out"
