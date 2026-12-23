// Translates the tests of ThreeTen-Backport to Pasthon (#452), with the types that Java's own compiler finds: port.sh runs it.
// A call that ours has no routine for leaves its test out, with the reason in skipped.txt; refused.txt names the tests that the
// Pasthon compiler refuses, or where ours differs on purpose.
import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.tools.*;

class Port {
    static class No extends RuntimeException { No(String why) { super(why); } }
    record Param(String name, String type) {}
    record Sig(String name, String self, List<Param> params, String result) {}
    static Map<String, List<Sig>> sigs = new HashMap<>();
    static Map<String, String> refused = new HashMap<>();
    static Trees trees;
    static CompilationUnitTree unit;
    static final Set<String> KEYWORDS = Set.of("and", "or", "not", "mod", "div", "in", "is", "of", "to", "do", "type", "end", "until", "unit", "test", "program", "function", "procedure", "record", "case", "then", "with", "var", "let", "uses", "object", "result", "string", "real", "set", "array", "file", "next", "by", "step", "min", "max", "abs", "pass", "constant", "expected");

    static void readSigs(Path p) throws Exception {
        var m = java.util.regex.Pattern.compile("^export (?:unsafe )?(?:function|procedure) (\\w+)(?:\\[[^\\]]*\\])?\\((.*?)\\)(?:: ([^\\n]*))?$", java.util.regex.Pattern.MULTILINE | java.util.regex.Pattern.DOTALL).matcher(Files.readString(p));
        while (m.find()) {
            String l = m.group(1) + "(" + m.group(2).trim().replaceAll("\\s+", " ") + "): " + (m.group(3) == null ? "" : m.group(3));
            int i = l.indexOf('('), j = l.lastIndexOf("): ");
            String name = l.substring(0, i), ps = l.substring(i + 1, j), res = l.substring(j + 3).trim();
            List<String> parts = new ArrayList<>(); int d = 0, from = 0;
            for (int k = 0; k < ps.length(); k++) { char c = ps.charAt(k); if (c == '(' || c == '[') d++; if (c == ')' || c == ']') d--; if (c == ',' && d == 0) { parts.add(ps.substring(from, k)); from = k + 1; } }
            if (!ps.isBlank()) parts.add(ps.substring(from));
            List<Param> out = new ArrayList<>(); String type = "";
            for (int k = parts.size() - 1; k >= 0; k--) { String q = parts.get(k).trim(); if (q.isEmpty()) continue; int c = q.indexOf(':'); if (c > 0) { type = q.substring(c + 1).split(":=")[0].trim(); q = q.substring(0, c); } if (q.trim().startsWith("var ")) q = q.trim().substring(4); out.add(0, new Param(q.trim(), type)); }
            String self = null;
            if (!out.isEmpty() && out.get(0).name.equals("this")) { self = out.get(0).type; out.remove(0); }
            sigs.computeIfAbsent(name, x -> new ArrayList<>()).add(new Sig(name, self, out, res));
        }
    }

    // letters that later versions of the JDK read in another way than the backport
    static final Set<String> CHANGED = Stream.of("DD", "F", "A", "AA", "AAA", "n", "nn", "nnn", "N", "NN", "NNN", "pppDD").map(s -> "\"" + s + "\"").collect(Collectors.toSet());
    static final Set<String> FORMAT_ENUMS = Set.of("TextStyle", "SignStyle", "ResolverStyle", "FormatStyle");
    static final Map<String, String> CONST = new HashMap<>();
    static {
        for (String c : List.of("LocalDate", "LocalTime", "LocalDateTime", "OffsetDateTime", "OffsetTime", "Instant", "ZoneOffset")) { CONST.put(c + ".MIN", c + ".min()"); CONST.put(c + ".MAX", c + ".max()"); }
        CONST.putAll(Map.of("LocalTime.MIDNIGHT", "midnight()", "LocalTime.NOON", "noon()", "ZoneOffset.UTC", "utc()", "Duration.ZERO", "ofSeconds(0)", "Period.ZERO", "period()", "Instant.EPOCH", "Instant.ofEpochSecond(0)", "Year.MIN_VALUE", "-999_999_999", "Year.MAX_VALUE", "999_999_999", "Long.MAX_VALUE", "9_223_372_036_854_775_807", "Long.MIN_VALUE", "(-9_223_372_036_854_775_807 - 1)"));
        CONST.putAll(Map.of("Integer.MAX_VALUE", "2_147_483_647", "Integer.MIN_VALUE", "-2_147_483_648", "IsoFields.WEEK_BASED_YEARS", "IsoUnit.WeekBasedYears", "IsoFields.QUARTER_YEARS", "IsoUnit.QuarterYears", "IsoFields.WEEK_OF_WEEK_BASED_YEAR", "IsoField.WeekOfWeekBasedYear", "IsoFields.WEEK_BASED_YEAR", "IsoField.WeekBasedYear", "IsoFields.QUARTER_OF_YEAR", "IsoField.QuarterOfYear", "IsoFields.DAY_OF_QUARTER", "IsoField.DayOfQuarter"));
    }
    static String camel(String s) {
        String r = Arrays.stream(s.split("_")).map(p -> p.substring(0, 1).toUpperCase() + p.substring(1).toLowerCase()).collect(Collectors.joining());
        return r.replaceAll("Nanos$", "Nanoseconds").replaceAll("Micros$", "Microseconds").replaceAll("Millis$", "Milliseconds").replaceAll("^Nano(?=Of)", "Nanosecond").replaceAll("^Micro(?=Of)", "Microsecond").replaceAll("^Milli(?=Of)", "Millisecond").replace("AmpmOfDay", "AmPmOfDay").replace("OfAmpm", "OfAmPm").replace("Ampm", "AmPm");
    }
    static String constant(String cls, String name) {
        String c = CONST.get(cls + "." + name);
        if (c != null) return c;
        if (cls.equals("ChronoField") || cls.equals("ChronoUnit") || cls.equals("Month") || cls.equals("DayOfWeek")) return cls + "." + camel(name);
        if (cls.equals("TimeDefinition")) return cls + "." + camel(name);
        if (cls.equals("JulianFields")) return "JulianField." + camel(name);
        if (FORMAT_ENUMS.contains(cls)) return cls + "." + camel(name);
        if (cls.equals("DateTimeFormatter")) { String s = name.equals("RFC_1123_DATE_TIME") ? "Rfc1123DateTime" : Arrays.stream(name.split("_")).map(w -> w.charAt(0) + w.substring(1).toLowerCase()).collect(Collectors.joining()); return s.substring(0, 1).toLowerCase() + s.substring(1) + "()"; }
        if (cls.equals("DecimalStyle")) return "decimalStyle()";
        if (cls.equals("Locale") && Set.of("ENGLISH", "US", "UK").contains(name)) return "english()";
        throw new No("constant " + cls + "." + name);
    }
    // our name of a factory, by class, name and number of arguments
    static String factory(String cls, String name, int n, List<? extends VariableElement> ps) {
        String first = ps.isEmpty() ? "" : simple(ps.get(0).asType());
        return switch (cls + "." + name) {
            case "LocalDate.of" -> "localDate"; case "LocalTime.of" -> "localTime"; case "LocalDateTime.of" -> "localDateTime"; case "OffsetDateTime.of" -> "offsetDateTime"; case "OffsetTime.of" -> "offsetTime";
            case "Year.of" -> "year"; case "YearMonth.of" -> "yearMonth"; case "MonthDay.of" -> "monthDay"; case "Period.of" -> "period"; case "Month.of" -> "monthOf"; case "DayOfWeek.of" -> "dayOfWeekOf";
            case "Duration.of" -> "Duration.ofUnits"; case "Duration.ofMillis" -> "ofMilliseconds"; case "Duration.ofNanos" -> "ofNanoseconds"; case "Period.ofYears", "Period.ofMonths" -> name;
            case "Period.ofDays" -> "period"; case "Instant.ofEpochMilli" -> "Instant.ofEpochMillisecond"; case "Instant.ofEpochSecond" -> "Instant.ofEpochSecond"; case "LocalDateTime.ofEpochSecond" -> "ofEpochSecond";
            case "LocalTime.ofNanoOfDay" -> "ofNanosecondOfDay"; case "ZoneOffset.ofHours", "ZoneOffset.ofHoursMinutes", "ZoneOffset.ofHoursMinutesSeconds" -> "zoneOffset";
            case "ValueRange.of" -> "valueRange"; case "Period.between" -> "Period.between"; case "Duration.between" -> "Duration.between"; case "TemporalAdjusters.next", "TemporalAdjusters.previous", "TemporalAdjusters.nextOrSame", "TemporalAdjusters.previousOrSame" -> name + "DayOfWeek";
            default -> name;
        };
    }
    static String routine(String cls, String name, int n) {
        String s = switch (name) {
            case "getNano" -> "nanosecond"; case "withNano" -> "withNanosecond"; case "plusNanos" -> "plusNanoseconds"; case "minusNanos" -> "minusNanoseconds"; case "plusMillis" -> "plusMilliseconds"; case "minusMillis" -> "minusMilliseconds";
            case "toNanos" -> "toNanoseconds"; case "toMillis" -> "toMilliseconds"; case "toMillisPart" -> "toMillisecondsPart"; case "toNanosPart" -> "toNanosecondsPart"; case "toEpochMilli" -> "toEpochMillisecond"; case "toNanoOfDay" -> "toNanosecondOfDay"; case "get", "getLong" -> "get";
            case "plus", "minus" -> n == 2 ? name + "Units" : name; case "until" -> n == 2 ? "unitsUntil" : "periodUntil"; case "normalized" -> "normalize"; case "millis" -> "toEpochMillisecond"; default -> name;
        };
        if (name.startsWith("get") && name.length() > 3 && Character.isUpperCase(name.charAt(3)) && s.equals(name)) s = name.substring(3, 4).toLowerCase() + name.substring(4);
        return s;
    }
    static String simple(TypeMirror t) { String s = t.toString(); int g = s.indexOf('<'); if (g >= 0) s = s.substring(0, g); return s.substring(s.lastIndexOf('.') + 1); }
    static String type(TypeMirror t) {
        String s = simple(t);
        return switch (s) {
            case "int", "long", "Integer", "Long", "short", "byte" -> "Integer"; case "boolean", "Boolean" -> "Boolean"; case "String", "CharSequence" -> "String"; case "char" -> "Char"; case "TemporalUnit", "TemporalField" -> s;
            case "LocalDate", "LocalTime", "LocalDateTime", "OffsetDateTime", "OffsetTime", "ZoneOffset", "Instant", "Duration", "Period", "Year", "YearMonth", "MonthDay", "Month", "DayOfWeek", "ChronoUnit", "ChronoField", "ValueRange", "ZoneId", "ZoneRules", "ZoneOffsetTransition", "ZoneOffsetTransitionRule", "TimeDefinition", "ZonedDateTime", "Clock" -> s;
            case "DateTimeFormatter", "DateTimeFormatterBuilder", "DecimalStyle", "TextStyle", "SignStyle", "ResolverStyle", "FormatStyle" -> s; case "TemporalAccessor" -> "ParsedFields"; case "Locale" -> "DateNames"; case "ParsePosition" -> "Integer";
            case "TemporalAdjuster" -> "function(LocalDate): LocalDate";
            case "List" -> { if (t instanceof DeclaredType dt && dt.getTypeArguments().size() == 1) yield "List[" + type(dt.getTypeArguments().get(0)) + "]"; throw new No("type " + s); }
            default -> { if (t instanceof ArrayType a) yield "List[" + type(a.getComponentType()) + "]"; if (s.endsWith("[]")) throw new No("type " + s); throw new No("type " + s); }
        };
    }

    TreePath path; // of the method that is translated
    Element el(Tree t) { return trees.getElement(TreePath.getPath(unit, t)); }
    TypeMirror ty(Tree t) { return trees.getTypeMirror(TreePath.getPath(unit, t)); }
    boolean isNumber(Tree t) { TypeMirror m = ty(t); return m != null && Set.of("int", "long", "Integer", "Long", "short", "byte").contains(simple(m)); }
    Map<Element, ExpressionTree> setUp = new HashMap<>();
    Set<String> usedFields = new LinkedHashSet<>(), usedMethods = new LinkedHashSet<>();

    static String local(String n) {
        if (n.matches("[A-Z0-9_]+")) n = n.toLowerCase();
        n = n.replaceAll("_(?=[a-z])", "\0"); StringBuilder b = new StringBuilder(); boolean up = false; for (char c : n.toCharArray()) { if (c == 0) up = true; else { b.append(up ? Character.toUpperCase(c) : c); up = false; } } n = b.toString();
        if (KEYWORDS.contains(n) || sigs.containsKey(n) || n.equals("date") || n.equals("check")) n = "the" + Character.toUpperCase(n.charAt(0)) + n.substring(1);
        return n;
    }
    static String helper(String n) { return "help" + Character.toUpperCase(n.charAt(0)) + n.substring(1).replaceAll("_(.)", "$1"); }
    static String field(String n) { return "the" + local("x_" + n).substring(1).replaceAll("^(\\d)", "$1").replaceAll("^_", ""); }
    static String text(String s) {
        // the text of a formatter has our names
        if (s.matches("(?s).*\\b(Value|Text|Fraction|Offset|LocalizedOffset|Localized|ZoneText|Pad|ReducedValue)\\(.*")) { s = s.replaceAll("\\bNano(?=Of)", "Nanosecond").replaceAll("\\bMicro(?=Of)", "Microsecond").replaceAll("\\bMilli(?=Of)", "Millisecond"); var m = java.util.regex.Pattern.compile("\\b(NORMAL|ALWAYS|NEVER|NOT_NEGATIVE|EXCEEDS_PAD|FULL|SHORT|NARROW|MEDIUM|LONG)\\b").matcher(s); s = m.replaceAll(q -> camel(q.group(1))); }
        StringBuilder b = new StringBuilder("\"");
        for (char c : s.toCharArray()) switch (c) { case '"' -> b.append("\\\""); case '\\' -> b.append("\\\\"); case '{' -> b.append("\\{"); case '}' -> b.append("}"); case '\n' -> b.append("\\n"); default -> { if (c > 126 || c < 32) throw new No("a text with other characters"); b.append(c); } }
        return b.append('"').toString();
    }
    static String number(String s) { boolean neg = s.startsWith("-"); if (neg) s = s.substring(1); if (s.length() > 4) { StringBuilder b = new StringBuilder(); for (int i = 0; i < s.length(); i++) { if (i > 0 && (s.length() - i) % 3 == 0) b.append('_'); b.append(s.charAt(i)); } s = b.toString(); } return neg ? "-" + s : s; }

    String args(String name, String self, String result, List<String> as) {
        String key = name.substring(name.lastIndexOf('.') + 1);
        if ("TemporalAccessor".equals(self)) self = "ParsedFields";
        Sig best = null;
        for (Sig s : sigs.getOrDefault(key, List.of())) {
            if (s.params.size() < as.size()) continue;
            if (self != null && !(self.equals(s.self) || self.equals("ZoneOffset") && "ZoneId".equals(s.self) || s.self != null && s.self.equals("TemporalField") && self.endsWith("Field") || s.self != null && s.self.equals("TemporalUnit") && self.endsWith("Unit"))) continue;
            if (self == null && (s.self != null || result != null && !s.result.equals(result))) continue;
            if (best == null || s.params.size() < best.params.size()) best = s;
        }
        if (best == null) throw new No("no routine " + (self == null ? "" : self + ".") + key + "/" + as.size());
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < as.size(); i++) b.append(i == 0 ? "" : ", " + best.params.get(i).name + ": ").append(as.get(i));
        return b.toString();
    }

    String paren(ExpressionTree e) { String s = tr(e); return e instanceof BinaryTree || e instanceof ConditionalExpressionTree || e instanceof UnaryTree || s.startsWith("-") || e instanceof MethodInvocationTree m && OPERATORS.contains(el(m).getSimpleName().toString()) && s.contains(" ") && !s.matches("[\\w.]*\\(.*") ? "(" + s + ")" : s; }
    static final Set<String> OPERATORS = Set.of("equals", "isAfter", "isBefore", "isValidValue", "isValidIntValue", "plus", "minus", "multipliedBy", "addTo", "subtractFrom");
    boolean isTrue(ExpressionTree e, String v) { return e instanceof LiteralTree l && String.valueOf(l.getValue()).equals(v) && l.getValue() instanceof Boolean; }

    String tr(ExpressionTree e) {
        switch (e) {
            case ParenthesizedTree p -> { String s = tr(p.getExpression()); return p.getExpression() instanceof BinaryTree || p.getExpression() instanceof ConditionalExpressionTree ? "(" + s + ")" : s; }
            case LiteralTree l -> { Object v = l.getValue(); if (v == null) throw new No("null"); if (v instanceof String s) return text(s); if (v instanceof Character c) return "'" + c + "'"; if (v instanceof Double) throw new No("a real number"); return v instanceof Number ? number(v.toString()) : v.toString(); }
            case TypeCastTree c -> { return tr(c.getExpression()); }
            case UnaryTree u -> { return switch (u.getKind()) { case UNARY_MINUS -> { String s = paren(u.getExpression()); yield s.equals("9_223_372_036_854_775_808") || s.startsWith("(-") ? s.startsWith("(") ? "-" + s : constant("Long", "MIN_VALUE") : "-" + s; } case LOGICAL_COMPLEMENT -> "not " + paren(u.getExpression()); case UNARY_PLUS -> tr(u.getExpression()); default -> throw new No("operator " + u.getKind()); }; }
            case ConditionalExpressionTree c -> { return "if " + tr(c.getCondition()) + " then " + paren(c.getTrueExpression()) + " else " + paren(c.getFalseExpression()); }
            case BinaryTree b -> { return binary(b); }
            case IdentifierTree i -> {
                Element x = el(i);
                if (x.getKind() == ElementKind.FIELD && simple(x.asType()).equals("DateTimeFormatterBuilder")) { usesBuilder = true; return "builder"; }
                if (x.getKind() == ElementKind.ENUM_CONSTANT || x.getKind() == ElementKind.FIELD) {
                    if (!x.getEnclosingElement().getSimpleName().toString().startsWith("Test")) return constant(x.getEnclosingElement().getSimpleName().toString(), x.getSimpleName().toString());
                    usedFields.add(x.getSimpleName().toString());
                    return field(x.getSimpleName().toString()) + "()";
                }
                if (x.getKind() != ElementKind.ENUM_CONSTANT && simple(x.asType()).equals("DateTimeFormatterBuilder")) return local(i.getName().toString());
                if (setUp.containsKey(x)) return paren(setUp.get(x));
                return local(i.getName().toString());
            }
            case MemberSelectTree m -> {
                Element x = el(m);
                if (x.getSimpleName().contentEquals("length") && ty(m.getExpression()) instanceof ArrayType) return paren(m.getExpression()) + ".length()";
                if (x.getEnclosingElement().getSimpleName().toString().startsWith("Test")) { usedFields.add(x.getSimpleName().toString()); return field(x.getSimpleName().toString()) + "()"; }
                return constant(x.getEnclosingElement().getSimpleName().toString(), x.getSimpleName().toString());
            }
            case ArrayAccessTree a -> { return paren(a.getExpression()) + "[" + tr(a.getIndex()) + "]"; }
            case NewArrayTree n -> { if (n.getInitializers() == null) throw new No("new array"); return n.getInitializers().stream().map(this::tr).collect(Collectors.joining(", ", "[", "]")); }
            case MethodInvocationTree m -> { return call(m); }
            case NewClassTree n when simple(ty(n)).equals("DateTimeFormatterBuilder") -> { return chain(n); }
            case NewClassTree n when simple(ty(n)).equals("ParsePosition") -> { return tr(n.getArguments().get(0)); }
            default -> throw new No(e.getKind().toString());
        }
    }

    String binary(BinaryTree b) {
        ExpressionTree l = b.getLeftOperand(), r = b.getRightOperand();
        String op = switch (b.getKind()) { case PLUS -> "+"; case MINUS -> "-"; case MULTIPLY -> "*"; case DIVIDE -> "div"; case REMAINDER -> "mod"; case EQUAL_TO -> "="; case NOT_EQUAL_TO -> "<>"; case LESS_THAN -> "<"; case GREATER_THAN -> ">"; case LESS_THAN_EQUAL -> "<="; case GREATER_THAN_EQUAL -> ">="; case CONDITIONAL_AND -> "and"; case CONDITIONAL_OR -> "or"; default -> throw new No("operator " + b.getKind()); };
        if (l instanceof MethodInvocationTree m && el(m).getSimpleName().contentEquals("compareTo") && tr(r).equals("0")) {
            String x = paren(((MemberSelectTree) m.getMethodSelect()).getExpression()), y = paren(m.getArguments().get(0));
            return op.equals("=") ? "compare(" + x + ", b: " + y + ") = Order.Equal" : x + " " + op + " " + y;
        }
        if (b.getKind() == Tree.Kind.PLUS && simple(ty(b)).equals("String")) return "\"" + part(l) + part(r) + "\"";
        return paren2(l) + " " + op + " " + paren2(r);
    }
    String paren2(ExpressionTree e) { return e instanceof LiteralTree || e instanceof UnaryTree ? tr(e) : paren(e); }
    String part(ExpressionTree e) { String s = tr(e); return s.startsWith("\"") && s.endsWith("\"") && !(e instanceof MethodInvocationTree) ? s.substring(1, s.length() - 1) : "{" + s + "}"; }

    // a call of a static method of the zones and the clocks
    String zoned(String cls, String name, List<? extends ExpressionTree> a) {
        if (a.stream().anyMatch(x -> x instanceof LiteralTree l && l.getValue() == null) && !name.equals("ofLocal") && !cls.equals("ZoneOffsetTransitionRule")) throw new No("null");
        java.util.function.IntFunction<String> t = i -> tr(a.get(i)), p = i -> paren(a.get(i));
        return switch (cls + "." + name) {
            case "ZoneId.of" -> "zoneId(" + t.apply(0) + (a.size() > 1 ? ", aliases: " + t.apply(1) : "") + ").value()";
            case "ZoneId.ofOffset" -> "ofOffset(" + t.apply(0) + ", offset: " + t.apply(1) + ")";
            case "ZoneId.systemDefault" -> "systemDefault()";
            case "ZonedDateTime.parse" -> { if (a.size() > 1) throw new No("parse with a formatter"); yield "ZonedDateTime.parse(" + t.apply(0) + ", find: (zoneName) => zoneId(zoneName)).value()"; }
            case "ZonedDateTime.of" -> a.size() == 2 ? "zonedDateTime(" + t.apply(0) + ", zone: " + t.apply(1) + ")" : a.size() == 3 ? "zonedDateTime(" + t.apply(0) + ", time: " + t.apply(1) + ", zone: " + t.apply(2) + ")"
                : "localDate(" + t.apply(0) + ", month: " + t.apply(1) + ", day: " + t.apply(2) + ").atTime(" + t.apply(3) + ", minute: " + t.apply(4) + ", second: " + t.apply(5) + ", nanosecond: " + t.apply(6) + ").atZone(" + t.apply(7) + ")";
            case "ZonedDateTime.ofLocal" -> "ofLocal(" + t.apply(0) + ", zone: " + t.apply(1) + ", preferred: " + option(a.get(2)) + ")";
            case "ZonedDateTime.ofStrict" -> "ofStrict(" + t.apply(0) + ", offset: " + t.apply(1) + ", zone: " + t.apply(2) + ").value()";
            case "ZonedDateTime.ofInstant", "OffsetDateTime.ofInstant", "OffsetTime.ofInstant", "LocalDateTime.ofInstant", "LocalDate.ofInstant", "LocalTime.ofInstant" -> a.size() == 3 ? p.apply(0) + ".toInstant(" + t.apply(1) + ").atZone(" + t.apply(2) + ")" : cls + ".ofInstant(" + t.apply(0) + ", zone: " + t.apply(1) + ")";
            case "ZoneRules.of" -> { if (a.size() == 5) yield "zoneRules(" + t.apply(0) + ", offset: " + t.apply(1) + ", standardTransitions: " + t.apply(2) + ", transitions: " + t.apply(3) + ", lastRules: " + t.apply(4) + ")"; yield "zoneRules(" + t.apply(0) + ")"; }
            case "ZoneOffsetTransition.of" -> "zoneOffsetTransition(" + t.apply(0) + ", offsetBefore: " + t.apply(1) + ", offsetAfter: " + t.apply(2) + ")";
            case "ZoneOffsetTransitionRule.of" -> "zoneOffsetTransitionRule(" + t.apply(0) + ", dayOfMonthIndicator: " + t.apply(1) + ", dayOfWeek: " + option(a.get(2)) + ", time: " + t.apply(3) + ", midnightEndOfDay: " + t.apply(4) + ", timeDefinition: " + t.apply(5) + ", standardOffset: " + t.apply(6) + ", offsetBefore: " + t.apply(7) + ", offsetAfter: " + t.apply(8) + ")";
            case "Clock.systemUTC" -> "systemClock()"; case "Clock.systemDefaultZone" -> "systemClock(systemDefault())"; case "Clock.system" -> "systemClock(" + t.apply(0) + ")";
            case "Clock.fixed" -> "fixedClock(" + t.apply(0) + ", zone: " + t.apply(1) + ")"; case "Clock.offset" -> "offsetClock(" + t.apply(0) + ", by: " + t.apply(1) + ")"; case "Clock.tick" -> "tickClock(" + t.apply(0) + ", every: " + t.apply(1) + ")";
            case "Clock.tickSeconds" -> "tickClock(systemClock(" + t.apply(0) + "), every: ofSeconds(1))"; case "Clock.tickMinutes" -> "tickClock(systemClock(" + t.apply(0) + "), every: ofMinutes(1))";
            default -> { if (name.equals("now") && !cls.startsWith("Chrono") && a.size() < 2) yield cls + ".now(" + (a.isEmpty() ? "" : t.apply(0)) + ")"; yield null; }
        };
    }
    String option(ExpressionTree e) { return e instanceof LiteralTree l && l.getValue() == null ? "None" : "Some(" + tr(e) + ")"; }
    // what gives null in Java if there is none
    boolean isOption(ExpressionTree e) { return e instanceof MethodInvocationTree m && (Set.of("nextTransition", "previousTransition").contains(el(m).getSimpleName().toString()) || el(m).getSimpleName().contentEquals("getTransition") || el(m).getSimpleName().contentEquals("getDayOfWeek") && el(m).getEnclosingElement().getSimpleName().contentEquals("ZoneOffsetTransitionRule")); }
    boolean optional;

    String call(MethodInvocationTree m) {
        boolean keep = optional; optional = false;
        return callOf(m) + (isOption(m) && !keep ? ".value()" : "");
    }
    String asOption(ExpressionTree e) { if (!isOption(e)) throw new No("null"); optional = true; return tr(e); }
    static final Set<String> BY_INSTANT = Set.of("OffsetDateTime", "OffsetTime", "ZonedDateTime");

    // a builder with the calls that are chained to it: each is a statement before the one that is translated
    boolean usesBuilder; int cur = 1, made;
    String chain(ExpressionTree e) {
        if (e instanceof NewClassTree) { String v = "made" + (++made); line(cur, "var " + v + " := dateTimeFormatterBuilder()"); return v; }
        if (!(e instanceof MethodInvocationTree m) || !(m.getMethodSelect() instanceof MemberSelectTree s) || !el(m).getEnclosingElement().getSimpleName().contentEquals("DateTimeFormatterBuilder")) return tr(e);
        String v = chain(s.getExpression()), n = el(m).getSimpleName().toString(); var a = m.getArguments(); List<String> as = a.stream().map(this::tr).toList();
        if (n.startsWith("appendChronology")) throw new No("DateTimeFormatterBuilder." + n);
        String c = switch (n + "/" + a.size()) {
            case "appendText/2" -> as.get(0) + (simple(ty(a.get(1))).equals("TextStyle") ? ", style: " : ", texts: ") + as.get(1);
            case "appendValueReduced/4" -> as.get(0) + ", width: " + as.get(1) + ", maxWidth: " + as.get(2) + (isNumber(a.get(3)) ? ", baseValue: " : ", baseDate: ") + as.get(3);
            case "appendLocalized/2" -> option(a.get(0)) + ", time: " + option(a.get(1));
            case "appendZoneText/2" -> throw new No("DateTimeFormatterBuilder." + n);
            default -> args(n, "DateTimeFormatterBuilder", null, as);
        };
        line(cur, v + "." + n + "(" + c + ")"); return v;
    }
    String position(ExpressionTree e) { if (e instanceof IdentifierTree) return "var " + tr(e); String v = "position" + (++made); line(cur, "var " + v + " := " + tr(e)); return "var " + v; }
    static final Set<String> CONVERTED = Set.of("LocalDate", "LocalTime", "LocalDateTime", "Instant", "OffsetDateTime", "OffsetTime", "ZonedDateTime", "Year", "YearMonth", "MonthDay", "Month", "DayOfWeek", "ZoneOffset", "ZoneId");
    // a call of a formatter, or null
    String formatted(String cls, String name, MethodInvocationTree m, List<? extends ExpressionTree> a) {
        if (a.stream().anyMatch(x -> x instanceof LiteralTree l && l.getValue() == null) && !name.equals("withZone") && !name.equals("withResolverFields") && !name.equals("appendLocalized")) { if (cls.startsWith("DateTimeFormatter") || cls.equals("DecimalStyle") || name.equals("getDisplayName")) throw new No("null"); return null; }
        ExpressionTree on = m.getMethodSelect() instanceof MemberSelectTree s ? s.getExpression() : null;
        if (cls.equals("DateTimeFormatterBuilder")) { if (name.equals("toFormatter")) return chain(on) + ".toFormatter(" + (a.isEmpty() ? "" : tr(a.get(0))) + ")"; if (name.equals("getLocalizedDateTimePattern")) throw new No(cls + "." + name); return chain(m); }
        if (name.equals("getDisplayName")) return paren(on) + ".displayName(" + tr(a.get(0)) + ")";
        if (name.equals("parse") && CONVERTED.contains(cls) && a.size() == 2 && simple(ty(a.get(1))).equals("DateTimeFormatter")) return cls + ".parse(" + tr(a.get(0)) + ", formatter: " + tr(a.get(1)) + ").value()";
        if (name.equals("from") && CONVERTED.contains(cls) && simple(ty(a.get(0))).equals("TemporalAccessor")) return paren(a.get(0)) + ".to" + cls + "().value()";
        if (name.equals("format") && a.size() == 1 && simple(ty(a.get(0))).equals("DateTimeFormatter")) return paren(on) + ".format(" + tr(a.get(0)) + ")";
        if (cls.equals("DecimalStyle")) return switch (name) { case "of" -> "ofNames(" + tr(a.get(0)) + ")"; case "ofDefaultLocale" -> "ofNames(english())"; case "getAvailableLocales" -> throw new No("DecimalStyle." + name); case "toString", "equals" -> null; case "convertToDigit", "convertNumberToI18N" -> throw new No("DecimalStyle." + name + ": not public"); default -> paren(on) + "." + routine(cls, name, a.size()) + "(" + a.stream().map(this::tr).collect(Collectors.joining()) + ")"; };
        if (!cls.equals("DateTimeFormatter")) return null;
        return switch (name) {
            case "ofPattern" -> "ofPattern(" + tr(a.get(0)) + (a.size() > 1 ? ", names: " + tr(a.get(1)) : "") + ")";
            case "ofLocalizedDate" -> "localizedDate(" + tr(a.get(0)) + ")"; case "ofLocalizedTime" -> "localizedTime(" + tr(a.get(0)) + ")"; case "ofLocalizedDateTime" -> "localizedDateTime(" + tr(a.get(0)) + ", time: " + tr(a.get(a.size() - 1)) + ")";
            case "format" -> paren(on) + ".format(" + tr(a.get(0)) + ")";
            case "parse" -> { String p = paren(on) + ".parse(" + tr(a.get(0)) + ").value()"; if (a.size() == 1) yield p; if (!(a.get(1) instanceof MemberSelectTree q) || !q.getIdentifier().contentEquals("FROM")) throw new No("a query"); yield p + ".to" + q.getExpression() + "().value()"; }
            case "parseUnresolved" -> { String o = paren(on), x = tr(a.get(0)); yield o + ".parseUnresolved(" + x + ", " + position(a.get(1)) + ").value()"; }
            case "withLocale" -> paren(on) + ".withNames(" + tr(a.get(0)) + ")";
            case "withZone" -> paren(on) + ".withZone(" + option(a.get(0)) + ")";
            case "withDecimalStyle", "withResolverStyle" -> paren(on) + "." + name + "(" + tr(a.get(0)) + ")";
            case "withResolverFields" -> paren(on) + ".withResolverFields(" + (a.get(0) instanceof LiteralTree || a.get(0) instanceof TypeCastTree ? "None" : a.stream().map(this::tr).collect(Collectors.joining(", ", "[", "]"))) + ")";
            case "getZone", "getResolverStyle", "getDecimalStyle" -> paren(on) + "." + routine(cls, name, 0) + "()"; case "toString", "equals" -> null;
            default -> throw new No("DateTimeFormatter." + name);
        };
    }

    String callOf(MethodInvocationTree m) {
        ExecutableElement x = (ExecutableElement) el(m);
        String cls = x.getEnclosingElement().getSimpleName().toString(), name = x.getSimpleName().toString();
        List<? extends ExpressionTree> a = m.getArguments();
        if (name.equals("buildAccessor") && a.size() == 3 && !simple(ty(a.get(0))).equals("LocalDate")) return a.get(1) instanceof LiteralTree l && l.getValue() == null ? tr(a.get(0)) : paren(a.get(0)) + ".atOffset(ZoneOffset.parse(" + tr(a.get(1)) + ").value())";
        if (cls.startsWith("Test")) { usedMethods.add(x.toString()); StringBuilder b = new StringBuilder(helper(name) + "("); int last = x.getParameters().size() - 1; boolean spread = x.isVarArgs() && !(a.size() == last + 1 && ty(a.get(last)) instanceof ArrayType);
            for (int i = 0; i < (spread ? last : a.size()); i++) b.append(i == 0 ? "" : ", " + local(x.getParameters().get(i).getSimpleName().toString()) + ": ").append(tr(a.get(i)));
            if (spread) b.append(last == 0 ? "" : ", " + local(x.getParameters().get(last).getSimpleName().toString()) + ": ").append(a.subList(last, a.size()).stream().map(this::tr).collect(Collectors.joining(", ", "[", "]")));
            return b + ")"; }
        if (cls.equals("ParsePosition")) { if (name.equals("getIndex")) return tr(((MemberSelectTree) m.getMethodSelect()).getExpression()); throw new No("ParsePosition." + name); }
        { String f = formatted(cls, name, m, a); if (f != null) return f; }
        if (cls.equals("Locale") && name.equals("getDefault")) return "english()";
        if (cls.equals("AbstractTest") && name.equals("isIsoLeap")) return "isLeapYear(" + tr(a.get(0)) + ")";
        if (cls.equals("Math") && (name.equals("abs") || name.equals("min") || name.equals("max"))) return name + "(" + a.stream().map(this::tr).collect(Collectors.joining(", ")) + ")";
        if ((cls.equals("Integer") || cls.equals("Long")) && name.equals("toString") || cls.equals("String") && name.equals("valueOf")) return "\"{" + tr(a.get(0)) + "}\"";
        if (x.getModifiers().contains(Modifier.STATIC)) {
            if (name.equals("values")) return "for v in " + cls + " do v";
            String z = zoned(cls, name, a);
            if (z != null) return z;
            if (name.equals("parse") && a.size() == 1 || cls.equals("ZoneOffset") && name.equals("of")) return cls + ".parse(" + tr(a.get(0)) + ").value()";
            if (name.equals("from") || name.equals("now") || name.equals("ofInstant") || name.equals("parse") || cls.startsWith("Date") || cls.startsWith("Zone") && !cls.equals("ZoneOffset") || cls.startsWith("Clock") || cls.equals("EnumSet") || cls.equals("Arrays") || cls.equals("String") || cls.equals("TemporalQueries") || cls.equals("MockSimplePeriod")) throw new No(cls + "." + name);
            String f = factory(cls, name, a.size(), x.getParameters());
            List<String> as = a.stream().map(this::tr).toList();
            if (cls.equals("Period") && name.equals("ofDays")) return "period(days: " + as.get(0) + ")";
            if (f.equals("zoneOffset")) return "zoneOffset(hours: " + as.get(0) + (as.size() > 1 ? ", minutes: " + as.get(1) : "") + (as.size() > 2 ? ", seconds: " + as.get(2) : "") + ")";
            if (f.equals("localDateTime") && as.size() > 2) { String d = "localDate(" + as.get(0) + ", month: " + as.get(1) + ", day: " + as.get(2) + ").atTime(" + as.get(3); String[] ns = {"minute", "second", "nanosecond"}; for (int i = 4; i < as.size(); i++) d += ", " + ns[i - 4] + ": " + as.get(i); return d + ")"; }
            if (f.equals("localDateTime")) return paren(a.get(0)) + ".atTime(" + as.get(1) + ")";
            if (f.equals("valueRange")) { String s = "valueRange(" + as.get(0); return as.size() == 2 ? s + ", maximum: " + as.get(1) + ")" : as.size() == 3 ? s + ", maximum: " + as.get(2) + ", smallestMaximum: Some(" + as.get(1) + "))" : s + ", maximum: " + as.get(3) + ", largestMinimum: Some(" + as.get(1) + "), smallestMaximum: Some(" + as.get(2) + "))"; }
            return f + "(" + args(f, null, cls.equals("TemporalAdjusters") ? null : type(x.getReturnType()), as) + ")";
        }
        if (!(m.getMethodSelect() instanceof MemberSelectTree s)) throw new No("call of " + name);
        ExpressionTree on = s.getExpression();
        String self = simple(ty(on)), o = paren(on);
        if (name.equals("equals")) { if (!simple(ty(a.get(0))).equals(self)) throw new No("equals of another type"); return o + " = " + paren(a.get(0)); }
        if (name.equals("toString")) return o + ".toString()";
        if (name.equals("compareTo")) throw new No(simple(ty(a.get(0))).equals(self) ? "compareTo other than with 0" : "compareTo of another type");
        if (cls.equals("Enum") && name.equals("name")) throw new No("Enum.name");
        if (self.equals("String")) { if (name.equals("substring") && a.size() == 1) return o + ".slice(" + tr(a.get(0)) + ", stop: " + o + ".byteLength())"; throw new No("String." + name); }
        if (Set.of("query", "hashCode", "format", "getFrom", "rangeRefinedBy", "toArray").contains(name) || self.startsWith("List") && !name.equals("size") && !name.equals("get") || self.equals("Class")) throw new No(cls + "." + name);
        if (self.startsWith("List")) return name.equals("size") ? o + ".length()" : o + "[" + tr(a.get(0)) + "]";
        if (self.equals("TemporalAdjuster") && name.equals("adjustInto")) return o + "(" + tr(a.get(0)) + ")";
        if (cls.equals("ChronoUnit") && name.equals("between")) return paren(a.get(0)) + ".unitsUntil(" + tr(a.get(1)) + ", unit: " + o + ")";
        if (name.equals("isAfter") && !BY_INSTANT.contains(self)) return o + " > " + paren(a.get(0));
        if (name.equals("isBefore") && !BY_INSTANT.contains(self)) return o + " < " + paren(a.get(0));
        if ((name.equals("isValidValue") || name.equals("isValidIntValue")) && a.size() == 1) return tr(a.get(0)) + " in " + o;
        if (name.equals("addTo")) return tr(a.get(0)) + " + " + o;
        if (name.equals("subtractFrom")) return tr(a.get(0)) + " - " + o;
        if (name.equals("adjustInto") && a.size() == 2) return paren(a.get(0)) + ".with(" + o + ", value: " + tr(a.get(1)) + ")";
        if (name.equals("adjustInto")) return paren(a.get(0)) + ".with(" + o + ")";
        if (name.equals("negated")) return "-" + o;
        if (name.equals("abs")) return "abs(" + tr(on) + ")";
        if (name.equals("multipliedBy")) return o + " * " + paren(a.get(0));
        if ((name.equals("plus") || name.equals("minus")) && a.size() == 1 && !Set.of("Month", "DayOfWeek").contains(self)) return o + (name.equals("plus") ? " + " : " - ") + paren(a.get(0));
        if (self.equals("Month") && (name.equals("plus") || name.equals("minus"))) return o + "." + name + "Months(" + tr(a.get(0)) + ")";
        if (self.equals("DayOfWeek") && (name.equals("plus") || name.equals("minus"))) return o + "." + name + "Days(" + tr(a.get(0)) + ")";
        String f = routine(self, name, a.size());
        return o + "." + f + "(" + args(f, self, null, a.stream().map(this::tr).toList()) + ")";
    }

    StringBuilder out;
    Set<String> loops = new HashSet<>();
    void line(int d, String s) { out.append("    ".repeat(d)).append(s).append('\n'); }
    int written; // statements that say something

    void block(int d, StatementTree s) { int n = out.length(); if (s instanceof BlockTree b) b.getStatements().forEach(x -> st(d, x)); else st(d, s); if (out.length() == n) line(d, "pass"); }
    void st(int d, StatementTree s) {
        cur = d;
        switch (s) {
            case BlockTree b -> b.getStatements().forEach(x -> st(d, x));
            case EmptyStatementTree x -> { }
            case VariableTree v -> {
                Element x = el(v);
                boolean fin = x.getModifiers().contains(Modifier.FINAL) || trees.getTypeMirror(TreePath.getPath(unit, v)) != null && isFinal(x);
                if (v.getInitializer() == null) { String t = type(x.asType()); line(d, "var " + local(v.getName().toString()) + ": " + t + " := " + switch (t) { case "String" -> "\"\""; case "Integer" -> "0"; case "Boolean" -> "false"; default -> throw new No("a variable without a value"); }); return; }
                if (simple(x.asType()).equals("DateTimeFormatterBuilder") && v.getInitializer() instanceof NewClassTree) { line(d, "var " + local(v.getName().toString()) + " := dateTimeFormatterBuilder()"); return; }
                if (simple(x.asType()).equals("ParsePosition")) fin = false;
                boolean typed = v.getInitializer() instanceof NewArrayTree || el(v.getInitializer()) != null && simple(ty(v.getInitializer())).endsWith("Unit");
                String e = tr(v.getInitializer());
                line(d, (fin ? "let " : "var ") + local(v.getName().toString()) + (typed && !(ty(v.getInitializer()) instanceof ArrayType q && false) ? ": " + type(x.asType()) : "") + " := " + e);
            }
            case ExpressionStatementTree e -> expr(d, e.getExpression());
            case IfTree i -> { line(d, "if " + tr(strip(i.getCondition())) + " then"); block(d + 1, i.getThenStatement()); if (i.getElseStatement() != null) { line(d, "else"); block(d + 1, i.getElseStatement()); } }
            case ReturnTree r -> line(d, r.getExpression() == null ? "return" : "return " + tr(r.getExpression()));
            case EnhancedForLoopTree f -> {
                ExpressionTree over = f.getExpression(); String o = over instanceof MethodInvocationTree m && el(m).getSimpleName().contentEquals("values") ? simple(((ArrayType) ty(over)).getComponentType()) : tr(over);
                line(d, "for " + local(f.getVariable().getName().toString()) + " in " + o + " do"); block(d + 1, f.getStatement());
            }
            case ForLoopTree f -> {
                if (f.getInitializer().size() == 1 && f.getInitializer().get(0) instanceof VariableTree v && f.getCondition() instanceof BinaryTree c && c.getLeftOperand() instanceof IdentifierTree ci && ci.getName().equals(v.getName()) && f.getUpdate().size() == 1 && f.getUpdate().get(0).toString().equals(v.getName() + "++") && (c.getKind() == Tree.Kind.LESS_THAN || c.getKind() == Tree.Kind.LESS_THAN_EQUAL)) {
                    String to = tr(c.getRightOperand());
                    if (c.getKind() == Tree.Kind.LESS_THAN) { try { to = number(String.valueOf(Long.parseLong(to.replace("_", "")) - 1)); } catch (NumberFormatException x) { to = paren(c.getRightOperand()) + " - 1"; } }
                    line(d, "for " + local(v.getName().toString()) + " := " + tr(v.getInitializer()) + " to " + to + " do"); block(d + 1, f.getStatement()); return;
                }
                for (StatementTree i : f.getInitializer()) if (i instanceof VariableTree v) line(d, (loops.add(local(v.getName().toString())) ? "var " : "") + local(v.getName().toString()) + " := " + tr(v.getInitializer())); else throw new No("for");
                line(d, "while " + tr(f.getCondition()) + " do"); block(d + 1, f.getStatement()); for (ExpressionStatementTree u : f.getUpdate()) expr(d + 1, u.getExpression());
            }
            case WhileLoopTree w -> { line(d, "while " + tr(strip(w.getCondition())) + " do"); block(d + 1, w.getStatement()); }
            default -> throw new No(s.getKind().toString());
        }
    }
    static ExpressionTree strip(ExpressionTree e) { return e instanceof ParenthesizedTree p ? p.getExpression() : e; }
    boolean isFinal(Element x) { return x instanceof com.sun.tools.javac.code.Symbol.VarSymbol v && (v.flags() & com.sun.tools.javac.code.Flags.EFFECTIVELY_FINAL) != 0; }

    void expr(int d, ExpressionTree e) {
        switch (e) {
            case AssignmentTree a -> line(d, tr(a.getVariable()) + " := " + tr(a.getExpression()));
            case CompoundAssignmentTree a -> { String v = tr(a.getVariable()); line(d, simple(ty(a.getVariable())).equals("String") ? v + " := \"{" + v + "}" + part(a.getExpression()) + "\"" : v + " := " + v + (a.getKind() == Tree.Kind.PLUS_ASSIGNMENT ? " + " : a.getKind() == Tree.Kind.MINUS_ASSIGNMENT ? " - " : " ? ") + paren(a.getExpression())); }
            case UnaryTree u -> line(d, (u.getKind().toString().endsWith("INCREMENT") ? "inc" : "dec") + "(var " + tr(u.getExpression()) + ")");
            case MethodInvocationTree m -> {
                ExecutableElement x = (ExecutableElement) el(m); String cls = x.getEnclosingElement().getSimpleName().toString(), n = x.getSimpleName().toString(); var a = m.getArguments();
                if (cls.equals("Assert")) {
                    if (m.toString().contains("hashCode()") || n.equals("assertNotNull")) return;
                    written++;
                    switch (n) {
                        case "assertNull" -> line(d, "assert " + asOption(a.get(0)) + " is None");
                        case "assertEquals", "assertSame" -> {
                            ExpressionTree p = a.get(0), q = a.get(1);
                            if (q instanceof LiteralTree nl && nl.getValue() == null) { line(d, "assert " + asOption(p) + " is None"); return; }
                            if (isTrue(q, "true")) line(d, "assert " + tr(p)); else if (isTrue(q, "false")) line(d, "assert not " + (p instanceof MethodInvocationTree pm && !Set.of("equals", "isAfter", "isBefore", "isValidValue", "isValidIntValue").contains(el(pm).getSimpleName().toString()) ? tr(p) : "(" + tr(p) + ")"));
                            else if (p instanceof MethodInvocationTree pm && el(pm).getSimpleName().contentEquals("compareTo")) { String o = switch (tr(q)) { case "-1" -> "Less"; case "0" -> "Equal"; case "1" -> "Greater"; default -> throw new No("compareTo as a number"); }; line(d, "assert compare(" + tr(((MemberSelectTree) pm.getMethodSelect()).getExpression()) + ", b: " + tr(pm.getArguments().get(0)) + ") = Order." + o); }
                            else { String l = simple(ty(p)), r = simple(ty(q)); if (!l.equals(r) && !(l.startsWith("Zone") && r.startsWith("Zone")) && !(isNumber(p) && isNumber(q)) && !l.startsWith("Temporal") && !r.startsWith("Temporal") && !(l.equals("Object") || r.equals("Object"))) throw new No("equality of " + l + " and " + r); line(d, "assert " + paren2(p) + " = " + paren2(q)); }
                        }
                        case "assertTrue" -> line(d, "assert " + tr(a.get(0)));
                        case "assertFalse" -> line(d, "assert not (" + tr(a.get(0)) + ")");
                        default -> throw new No(n);
                    }
                    return;
                }
                if (cls.equals("AbstractTest")) return; // about Java's serialized form
                written++;
                if (cls.equals("DateTimeFormatterBuilder") && !n.equals("toFormatter")) { if (a.stream().anyMatch(q -> q instanceof LiteralTree l && l.getValue() == null)) throw new No("null"); chain(m); return; }
                String c = call(m); line(d, x.getReturnType().getKind() == TypeKind.VOID ? c : "_ := " + c);
            }
            default -> throw new No(e.getKind().toString());
        }
    }

    record Result(String name, String text, List<String> calls) {}

    public static void main(String[] a) throws Exception {
        for (String f : a[2].split(":")) readSigs(Path.of(f));
        Path no = Path.of("refused.txt");
        if (Files.exists(no)) for (String l : Files.readAllLines(no)) refused.put(l.substring(0, l.indexOf(": ")), "left out: " + l.substring(l.indexOf(": ") + 2));
        JavaCompiler c = ToolProvider.getSystemJavaCompiler(); var fm = c.getStandardFileManager(null, null, null);
        List<Path> fs = new ArrayList<>(); for (int i = 4; i < a.length; i++) fs.add(Path.of(a[0], "test/java/org/threeten/bp", a[i] + ".java"));
        JavacTask task = (JavacTask) c.getTask(null, fm, d -> { if (d.getKind() == Diagnostic.Kind.ERROR) System.err.println(d); }, List.of("-proc:none", "-Xlint:none", "-sourcepath", a[0] + "/main/java:" + a[0] + "/test/java:" + a[1]), null, fm.getJavaFileObjectsFromPaths(fs));
        List<CompilationUnitTree> us = new ArrayList<>(); for (var u : task.parse()) us.add(u);
        task.analyze(); trees = Trees.instance(task);
        StringBuilder skipped = new StringBuilder(); int[] n = new int[3];
        for (var u : us) { unit = u; new Port().clazz((ClassTree) u.getTypeDecls().get(0), Path.of(a[3]), skipped, n); }
        Files.writeString(Path.of(a[3], "skipped.txt"), skipped);
        System.out.println(n[0] + " tests, " + n[1] + " that panic, " + n[2] + " not translated");
    }

    void clazz(ClassTree k, Path dir, StringBuilder skipped, int[] n) throws Exception {
        Map<String, MethodTree> methods = new LinkedHashMap<>(); Map<String, ExpressionTree> fields = new LinkedHashMap<>(); Map<String, VariableTree> decls = new HashMap<>(); Map<String, MethodTree> providers = new HashMap<>();
        for (Tree t : k.getMembers()) {
            if (t instanceof MethodTree m) {
                methods.put(el(m).toString(), m);
                String an = m.getModifiers().getAnnotations().toString();
                var p = java.util.regex.Pattern.compile("DataProvider\\(name = \"([^\"]*)\"").matcher(an); if (p.find()) providers.put(p.group(1), m);
                if (an.contains("BeforeMethod")) for (StatementTree s : m.getBody().getStatements()) { if (s instanceof ExpressionStatementTree e && e.getExpression() instanceof AssignmentTree as) fields.put(as.getVariable().toString(), as.getExpression()); if (s instanceof VariableTree v && v.getInitializer() != null) setUp.put(el(v), v.getInitializer()); }
            }
            if (t instanceof VariableTree v) { decls.put(v.getName().toString(), v); if (v.getInitializer() != null) fields.put(v.getName().toString(), v.getInitializer()); }
        }
        String title = k.getSimpleName().toString().substring(4).replaceAll("_(.)", "$1"); title = "Jdk" + title;
        StringBuilder tests = new StringBuilder(), panics = new StringBuilder(); List<String> arms = new ArrayList<>(); Set<String> uf = new LinkedHashSet<>(), um = new LinkedHashSet<>(), pf = new LinkedHashSet<>(), pm = new LinkedHashSet<>();
        for (Tree t : k.getMembers()) {
            if (!(t instanceof MethodTree m)) continue;
            String an = m.getModifiers().getAnnotations().toString();
            // the mark on a class makes every public method a test
            boolean marked = an.contains("@Test") || k.getModifiers().getAnnotations().toString().contains("@Test") && m.getModifiers().getFlags().contains(Modifier.PUBLIC) && m.getReturnType() != null && m.getReturnType().toString().equals("void") && !an.contains("Before") && !an.contains("After");
            if (!marked || an.contains("enabled = false")) continue;
            String name = m.getName().toString(); boolean exc = an.contains("expectedExceptions"); out = new StringBuilder(); written = 0; made = 0; loops.clear(); usedFields.clear(); usedMethods.clear();
            usesBuilder = m.getBody() != null && m.getBody().toString().matches("(?s).*\\bbuilder\\..*") && decls.containsKey("builder");
            try {
                if (refused.containsKey(title + "." + name)) throw new No(refused.get(title + "." + name));
                if (an.contains("NullPointerException")) throw new No("null");
                var dp = java.util.regex.Pattern.compile("dataProvider = \"([^\"]*)\"").matcher(an); List<String> rows = new ArrayList<>();
                String proc = local(name.replaceFirst("^test_?", "try_"));
                if (dp.find()) {
                    MethodTree p = providers.get(dp.group(1)); if (p == null) throw new No("provider elsewhere");
                    if (!(p.getBody().getStatements().get(0) instanceof ReturnTree r) || !(r.getExpression() instanceof NewArrayTree arr) || arr.getInitializers() == null) throw new No("provider that computes");
                    for (ExpressionTree row : arr.getInitializers()) { try { StringBuilder b = new StringBuilder(proc + "("); var vs = ((NewArrayTree) row).getInitializers(); for (int i = 0; i < vs.size(); i++) { int size = out.length(); String v = tr(vs.get(i)); if (i == 0 && (name.equals("test_appendPattern_valid") && CHANGED.contains(v) || name.equals("test_appendOffset_badPattern") && (v.equals("\"+H\"") || v.equals("\"+HMM\""))) || i == 0 && title.equals("JdkOffsetTime") && v.equals("\"00:00:00-09\"")) throw new No("later JDKs read this in another way: " + v); if (out.length() != size) { out.setLength(size); throw new No("a row that builds"); } b.append(i == 0 ? "" : ", " + local(m.getParameters().get(i).getName().toString()) + ": ").append(v); } rows.add(b + ")"); } catch (No e) { skipped.append(title + "." + name + ": a row, " + e.getMessage() + "\n"); } }
                    if (rows.isEmpty()) throw new No("no row left");
                }
                String ps = m.getParameters().stream().map(p -> local(p.getName().toString()) + ": " + type(el(p).asType())).collect(Collectors.joining(", "));
                if (exc || !rows.isEmpty()) { line(0, "procedure " + proc + (ps.isEmpty() ? "()" : "(" + ps + ")")); if (usesBuilder) line(1, "var builder := dateTimeFormatterBuilder()"); block(1, m.getBody()); line(0, ""); if (exc) { panics.append(out); if (rows.isEmpty()) arms.add(proc + "()"); else arms.addAll(rows); } else { line(0, "test \"" + name.replaceFirst("^test_?", "").replace('_', ' ') + "\""); rows.forEach(r -> line(1, r)); line(0, ""); } }
                else { line(0, "test \"" + name.replaceFirst("^test_?", "").replace('_', ' ') + "\""); if (usesBuilder) line(1, "var builder := dateTimeFormatterBuilder()"); block(1, m.getBody()); line(0, ""); }
                if (written == 0) throw new No("only of Java: serialized form, hash");
                StringBuilder check = new StringBuilder(); need(fields, decls, methods, new LinkedHashSet<>(usedFields), new LinkedHashSet<>(usedMethods), new LinkedHashSet<>(), new LinkedHashSet<>());
                if (exc) { pf.addAll(usedFields); pm.addAll(usedMethods); n[1]++; } else { uf.addAll(usedFields); um.addAll(usedMethods); tests.append(out(m, name, exc, rows)); n[0]++; }
            } catch (No e) { n[2]++; if (exc) { String s = out.toString(); if (panics.toString().endsWith(s) && !s.isEmpty()) { panics.setLength(panics.length() - s.length()); String proc = local(name.replaceFirst("^test_?", "try_")); arms.removeIf(q -> q.startsWith(proc + "(")); } } skipped.append(title + "." + name + ": " + e.getMessage() + "\n"); }
        }
        String head = "{ Translated by Port.java from " + k.getSimpleName() + ".java of ThreeTen-Backport: its licence is in LICENSE.txt. }\n\n";
        if (tests.length() > 0) Files.writeString(dir.resolve(title + ".pst"), "unit " + title + "\n\n" + head + "uses Clock, TimeFormat, Time, Strings\n\n" + need(fields, decls, methods, uf, um, new LinkedHashSet<>(), new LinkedHashSet<>()) + tests);
        if (!arms.isEmpty()) { StringBuilder b = new StringBuilder("program " + title + "Mistakes\n\n" + head + "uses Env, IO, Clock, TimeFormat, Time, Strings\n\n" + need(fields, decls, methods, pf, pm, new LinkedHashSet<>(), new LinkedHashSet<>()) + panics + "procedure call(n: Integer)\n    case n of\n"); for (int i = 0; i < arms.size(); i++) b.append("        " + (i + 1) + ": " + arms.get(i) + "\n"); Files.writeString(dir.resolve(title + "Mistakes.pst"), b + "        else: pass\n\ncase Integer.parse(args()[0]) of\n    Ok(n):\n        if n > " + arms.size() + " then\n            writeln(\"end\")\n        else\n            call(n)\n            writeln(\"no panic\")\n    Err(e): writeln(e)\n"); }
    }
    String out(MethodTree m, String name, boolean exc, List<String> rows) { return out.toString(); }

    // the fields and helpers that are used, as routines, with what these use in turn
    String need(Map<String, ExpressionTree> fields, Map<String, VariableTree> decls, Map<String, MethodTree> methods, Set<String> uf, Set<String> um, Set<String> df, Set<String> dm) {
        StringBuilder save = out, all = new StringBuilder(); Set<String> f0 = usedFields, m0 = usedMethods; usedFields = new LinkedHashSet<>(uf); usedMethods = new LinkedHashSet<>(um); int w = written;
        try {
            for (boolean more = true; more; ) {
                more = false;
                for (String f : List.copyOf(usedFields)) if (df.add(f)) { more = true; ExpressionTree e = fields.get(f); if (e == null) throw new No("field " + f); out = new StringBuilder(); cur = 1; made = 0; String v = tr(e); all.append("function " + field(f) + "(): " + type(el(decls.get(f)).asType()) + "\n" + out + "    return " + v + "\n\n"); }
                for (String h : List.copyOf(usedMethods)) if (dm.add(h)) {
                    more = true; loops.clear(); MethodTree m = methods.get(h); if (m == null) throw new No("helper " + h); out = new StringBuilder(); ExecutableElement x = (ExecutableElement) el(m); boolean v = x.getReturnType().getKind() == TypeKind.VOID;
                    line(0, (v ? "procedure " : "function ") + helper(m.getName().toString()) + "(" + m.getParameters().stream().map(p -> local(p.getName().toString()) + ": " + type(el(p).asType())).collect(Collectors.joining(", ")) + ")" + (v ? "" : ": " + type(x.getReturnType()))); block(1, m.getBody()); line(0, ""); all.append(out);
                }
            }
            return all.toString();
        } finally { out = save; usedFields = f0; usedMethods = m0; written = w; }
    }
}
