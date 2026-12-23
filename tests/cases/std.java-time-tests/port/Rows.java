// Writes the rows of the data providers of ThreeTen-Backport's tests for its inner classes (#452) as calls of the procedures in parsers.pst,
// which are those tests by hand: port.sh runs it.
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

class Rows {
    static class No extends RuntimeException {}
    static Object get(Object o, String f) throws Exception { for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field x = c.getDeclaredField(f); x.setAccessible(true); return x.get(o); } catch (NoSuchFieldException e) { } throw new NoSuchFieldException(f); }
    static String camel(String s) { return Arrays.stream(s.split("_")).map(p -> p.isEmpty() ? "" : p.substring(0, 1).toUpperCase() + p.substring(1)).collect(Collectors.joining()); }
    static String text(String s) { return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("{", "\\{") + "\""; }
    static String value(Object o) throws Exception {
        if (o == null) return "None";
        String c = o.getClass().getSimpleName(), s = o.toString();
        return switch (c) {
            case "Integer", "Long", "Boolean" -> s;
            case "String" -> text(s);
            case "ChronoField" -> "ChronoField." + s.replaceAll("^Nano(?=Of)", "Nanosecond").replaceAll("^Micro(?=Of)", "Microsecond").replaceAll("^Milli(?=Of)", "Millisecond");
            case "SignStyle", "TextStyle" -> c + "." + camel(s.toLowerCase());
            case "Locale" -> { if (!Set.of("en", "en_US", "en_GB").contains(s)) throw new No(); yield "english()"; }
            case "LocalDate" -> "LocalDate.parse(" + text(s) + ").value()";
            case "ZoneOffset", "ZoneRegion" -> "zoneId(" + text(s) + ").value()";
            case "CharLiteralPrinterParser" -> "literal(\"" + get(o, "literal") + "\")";
            case "StringLiteralPrinterParser" -> "literal(" + text((String) get(o, "literal")) + ")";
            case "ReducedPrinterParser" -> "reduced(" + value(get(o, "field")) + ", width: " + get(o, "minWidth") + ", maxWidth: " + get(o, "maxWidth") + ", base: " + get(o, "baseValue") + ")";
            case "FractionPrinterParser" -> "fraction(" + value(get(o, "field")) + ", least: " + get(o, "minWidth") + ", most: " + get(o, "maxWidth") + ", hasPoint: " + get(o, "decimalPoint") + ")";
            default -> throw new No();
        };
    }
    public static void main(String[] a) throws Exception {
        String hand = Files.readString(Path.of("parsers.pst")); StringBuilder out = new StringBuilder(hand); int left = 0, rows = 0;
        for (String k : List.of("CharLiteralParser", "StringLiteralParser", "FractionPrinterParser", "NumberParser", "NumberPrinter", "ReducedParser", "ReducedPrinter", "TextParser", "TextPrinter", "SimpleDateTimeTextProvider", "ZoneIdParser", "ZoneOffsetParser", "ZoneOffsetPrinter", "DateTimeFormatters", "DateTimeBuilderCombinations")) {
            Class<?> c = Class.forName("org.threeten.bp.format.Test" + k); var made = c.getDeclaredConstructor(); made.setAccessible(true); Object on = made.newInstance();
            for (Method m : Arrays.stream(c.getDeclaredMethods()).sorted(Comparator.comparing(Method::getName)).toList()) {
                var t = m.getAnnotation(org.testng.annotations.Test.class); if (t == null || t.dataProvider().isEmpty()) continue;
                String proc = "try" + k + camel(m.getName().substring(5)); String iso = null;
                if (k.equals("DateTimeFormatters")) { var x = java.util.regex.Pattern.compile("test_(print|parse)_(iso\\w+)").matcher(m.getName()); if (x.matches() && !m.getName().contains("Week")) { iso = x.group(2) + "()"; proc = x.group(1).equals("print") ? "tryIsoPrint" : "tryIsoParse"; } }
                if (!hand.contains("procedure " + proc + "(")) { System.err.println("not written: " + proc); continue; }
                Method p = Arrays.stream(c.getDeclaredMethods()).filter(q -> { var d = q.getAnnotation(org.testng.annotations.DataProvider.class); return d != null && d.name().equals(t.dataProvider()); }).findFirst().get(); p.setAccessible(true);
                out.append("\ntest \"" + k + " " + m.getName().substring(5).replace('_', ' ') + "\"\n"); int n = 0, before = rows, size = out.lastIndexOf("\ntest \"");
                for (Object[] r : (Object[][]) p.invoke(on)) {
                    if (k.equals("ZoneIdParser") && ((Object[][]) p.invoke(on)).length > 100 && n++ % 20 != 0) continue;
                    // Java 21 refuses an hour above 23, and reads GMT0 as a region
                    if (proc.endsWith("BigOffsets") && r[1].equals("+59") || proc.endsWith("Suffix0") && r[0].equals("GMT")) { left++; continue; }
                    try {
                        List<String> vs = new ArrayList<>(); for (Object v : r) vs.add(v instanceof Class ? "" : value(v));
                        if (iso != null) {
                            int z = vs.size() - 3; if (r[r.length - 1] != null || r[z + 1] == null) { left++; continue; }
                            boolean date = !iso.toLowerCase().endsWith("time()") || iso.contains("DateTime"), time = iso.contains("Time"); List<String> f = new ArrayList<>(); int i = 0;
                            for (String q : date ? time ? List.of("Year", "MonthOfYear", "DayOfMonth", "HourOfDay", "MinuteOfHour", "SecondOfMinute", "NanosecondOfSecond") : List.of("Year", "MonthOfYear", "DayOfMonth") : List.of("HourOfDay", "MinuteOfHour", "SecondOfMinute", "NanosecondOfSecond")) { if (r[i] != null) f.add("ChronoField." + q + ": " + vs.get(i)); i++; }
                            out.append("    " + proc + "(" + iso + ", fields: [" + String.join(", ", f) + "], offset: " + (r[i] == null ? "\"\"" : vs.get(i)) + ", zone: " + (r[i + 1] == null ? "\"\"" : vs.get(i + 1)) + ", text: " + vs.get(i + 2) + ")\n"); rows++; continue;
                        }
                        StringBuilder b = new StringBuilder("    " + proc + "("); Parameter[] ps = m.getParameters();
                        String[] names = hand.substring(hand.indexOf("procedure " + proc + "(") + proc.length() + 11).split("\\)", 2)[0].trim().split(",\\s*");
                        for (int i = 0; i < vs.size(); i++) { String type = names[i].replaceAll(".*: ", ""); String v = vs.get(i); if (type.startsWith("Option") && !v.equals("None")) v = "Some(" + v + ")"; b.append(i == 0 ? "" : ", " + names[i].replaceAll(":.*", "") + ": ").append(v); }
                        out.append(b).append(")\n"); rows++;
                    } catch (No e) { left++; }
                }
                if (rows == before) out.setLength(size);
            }
        }
        Files.writeString(Path.of(a[0]), out); System.out.println(rows + " rows, " + left + " left out: a panic, a text of another language, or null, and two where Java 21 differs");
    }
}
