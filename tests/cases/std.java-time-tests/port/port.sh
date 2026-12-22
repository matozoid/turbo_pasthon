#!/bin/sh
# Writes the tests in this case and in std.java-time-mistakes anew: `./port.sh BACKPORT`, a checkout of ThreeTen-Backport. Needs Java 21.
set -e
cd "$(dirname "$0")"
out=$(mktemp -d)
java --add-exports jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED Port.java "$1/src" stub ../../../../std/JavaTime.pst:../../../../std/JavaClock.pst "$out" \
    TestDuration TestPeriod TestInstant TestLocalDate TestLocalTime TestLocalDateTime TestOffsetDateTime TestOffsetDateTime_instants \
    TestOffsetTime TestZoneOffset TestMonth TestDayOfWeek temporal/TestYear temporal/TestYearMonth temporal/TestMonthDay \
    temporal/TestTemporalAdjusters temporal/TestIsoFields temporal/TestJulianFields temporal/TestValueRange temporal/TestChronoUnit \
    temporal/TestChronoField TestZonedDateTime TestZoneId TestClock_Fixed TestClock_Offset TestClock_System TestClock_Tick \
    zone/TestFixedZoneRules zone/TestStandardZoneRules zone/TestZoneOffsetTransition zone/TestZoneOffsetTransitionRule
../../../../build/pst fmt "$out" -r > /dev/null
rm -f ../Jdk*.pst ../../std.java-time-mistakes/Jdk*.pst
mv "$out"/*Mistakes.pst ../../std.java-time-mistakes/
mv "$out"/*.pst ..
mv "$out/skipped.txt" .
rmdir "$out"
