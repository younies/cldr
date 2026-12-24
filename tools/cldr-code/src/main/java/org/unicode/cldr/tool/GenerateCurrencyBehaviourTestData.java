package org.unicode.cldr.tool;

import com.ibm.icu.number.LocalizedNumberFormatter;
import com.ibm.icu.number.Notation;
import com.ibm.icu.number.NumberFormatter;
import com.ibm.icu.number.NumberFormatter.SignDisplay;
import com.ibm.icu.number.NumberFormatter.UnitWidth;
import com.ibm.icu.number.Precision;
import com.ibm.icu.util.Currency;
import com.ibm.icu.util.Currency.CurrencyUsage;
import com.ibm.icu.util.ULocale;
import com.ibm.icu.util.VersionInfo;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.unicode.cldr.util.CLDRPaths;

/**
 * Writes the expected values of common/testData/currency/behaviours/behaviours.tsv.
 *
 * <p>Each line of that file is one test input of a behaviour of TR35 currency formatting. This tool
 * formats each line with ICU4J and writes the result in the last column, "expected".
 *
 * <p>A line that is also in waiting.tsv gets no expected value. That file lists the lines for which
 * ICU4J has no value, or a value that does not follow the behaviour, with the reason. It also
 * records the ICU4J value, and this tool stops if ICU4J no longer gives that value.
 */
public class GenerateCurrencyBehaviourTestData {
    private static final Path DIR = Path.of(CLDRPaths.TEST_DATA, "currency", "behaviours");
    private static final String EXPECTED = "expected";

    public static void main(String[] args) throws IOException {
        Path file = DIR.resolve("behaviours.tsv");
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<String> columns = new ArrayList<>(Arrays.asList(lines.get(0).split("\t", -1)));
        if (columns.get(columns.size() - 1).equals(EXPECTED)) {
            columns.remove(columns.size() - 1); // written by an earlier run
        }
        if (!columns.get(0).equals("# behaviour_id")) {
            throw new IllegalStateException("Unexpected first column: " + columns.get(0));
        }
        Map<String, String> waiting = readWaiting(columns);
        Set<String> unusedWaiting = new LinkedHashSet<>(waiting.keySet());

        List<String> out = new ArrayList<>();
        out.add(String.join("\t", columns) + "\t" + EXPECTED);
        for (String line : lines.subList(1, lines.size())) {
            List<String> cells = Arrays.asList(line.split("\t", -1)).subList(0, columns.size());
            String key = String.join("\t", cells);
            Map<String, String> input = new LinkedHashMap<>();
            for (int i = 1; i < columns.size(); i++) {
                input.put(columns.get(i), cells.get(i));
            }
            String value = format(input);
            if (waiting.containsKey(key)) {
                if (!waiting.get(key).equals(value == null ? "" : value)) {
                    throw new IllegalStateException(
                            "waiting.tsv is out of date. ICU4J now gives \""
                                    + value
                                    + "\" for: "
                                    + key);
                }
                unusedWaiting.remove(key);
                value = "";
            } else if (value == null) {
                throw new IllegalStateException(
                        "ICU4J has no value for this line. Add it to waiting.tsv: " + key);
            }
            out.add(key + "\t" + value);
        }
        if (!unusedWaiting.isEmpty()) {
            throw new IllegalStateException(
                    "waiting.tsv has lines that are not in behaviours.tsv: " + unusedWaiting);
        }
        Files.write(file, out, StandardCharsets.UTF_8);
        System.out.println("Wrote " + file + " with ICU4J " + VersionInfo.ICU_VERSION);
    }

    /** Returns the ICU4J value of each line of waiting.tsv, by the line without that value. */
    private static Map<String, String> readWaiting(List<String> columns) throws IOException {
        List<String> lines = Files.readAllLines(DIR.resolve("waiting.tsv"), StandardCharsets.UTF_8);
        String header = String.join("\t", columns) + "\ticu4j\treason";
        if (!lines.get(0).equals(header)) {
            throw new IllegalStateException(
                    "waiting.tsv needs the columns of behaviours.tsv, then icu4j and reason");
        }
        Map<String, String> waiting = new LinkedHashMap<>();
        for (String line : lines.subList(1, lines.size())) {
            List<String> cells = Arrays.asList(line.split("\t", -1));
            if (cells.size() != columns.size() + 2 || cells.get(cells.size() - 1).isEmpty()) {
                throw new IllegalStateException("waiting.tsv: wrong columns or no reason: " + line);
            }
            waiting.put(
                    String.join("\t", cells.subList(0, columns.size())), cells.get(columns.size()));
        }
        return waiting;
    }

    /**
     * Formats one test input with ICU4J. The keys are the Input Sets of behaviours.tsv. An empty
     * value means that the spec piece of the behaviour does not use that Input Set.
     *
     * @return the formatted amount, or null if ICU4J has no API for the input
     * @throws IllegalArgumentException for an Input Set or a value that has no ICU4J setting here,
     *     so that a new one cannot pass unnoticed
     */
    static String format(Map<String, String> input) {
        String locale = null;
        String currency = null;
        String number = null;
        String cf = "";
        String nu = "";
        UnitWidth width = UnitWidth.SHORT;
        Precision precision = null;
        boolean compact = false;
        boolean cash = false;
        boolean plus = false;
        boolean appendIso = false;
        for (Map.Entry<String, String> entry : input.entrySet()) {
            String value = entry.getValue();
            if (value.isEmpty()) {
                continue;
            }
            switch (entry.getKey()) {
                case "locale":
                    locale = value;
                    break;
                case "currency":
                    currency = value;
                    break;
                case "number":
                    number = value;
                    break;
                case "currency_display":
                    width =
                            oneOf(
                                    entry,
                                    Map.of(
                                            "symbol", UnitWidth.SHORT,
                                            "symbolNarrow", UnitWidth.NARROW,
                                            "code", UnitWidth.ISO_CODE,
                                            "name", UnitWidth.FULL_NAME,
                                            "noCurrency", UnitWidth.HIDDEN));
                    break;
                case "format_length":
                    compact = oneOf(entry, Map.of("standard", false, "short", true));
                    break;
                case "locale_keyword_cf":
                    cf =
                            oneOf(
                                    entry,
                                    Map.of(
                                            "none", "",
                                            "standard", "-cf-standard",
                                            "account", "-cf-account"));
                    break;
                case "locale_keyword_nu":
                    if (!value.matches("[a-z0-9]{3,8}")) {
                        throw unknownValue(entry);
                    }
                    nu = value.equals("none") ? "" : "-nu-" + value;
                    break;
                case "currency_usage":
                    cash = oneOf(entry, Map.of("standard", false, "cash", true));
                    break;
                case "precision":
                    precision = precision(entry);
                    break;
                case "explicit_plus":
                    plus = oneOf(entry, Map.of("no", false, "yes", true));
                    break;
                case "append_iso":
                    appendIso = oneOf(entry, Map.of("no", false, "yes", true));
                    break;
                default:
                    throw new IllegalArgumentException(
                            "No ICU4J setting for the Input Set " + entry.getKey());
            }
        }
        if (locale == null || currency == null || number == null) {
            throw new IllegalArgumentException("locale, currency and number are needed: " + input);
        }
        if (cash && precision != null) {
            throw new IllegalArgumentException("currency_usage and precision both set a precision");
        }
        if (plus && !cf.isEmpty()) {
            throw new IllegalArgumentException("No ICU4J setting yet for explicit_plus with cf");
        }
        if (appendIso) {
            return null; // ICU4J has no API for currencyPatternAppendISO
        }

        String keywords = cf + nu;
        ULocale uLocale =
                ULocale.forLanguageTag(
                        locale.replace('_', '-') + (keywords.isEmpty() ? "" : "-u" + keywords));
        LocalizedNumberFormatter formatter =
                NumberFormatter.withLocale(uLocale)
                        .unit(Currency.getInstance(currency))
                        .unitWidth(width);
        if (compact) {
            formatter = formatter.notation(Notation.compactShort());
        }
        if (cash) {
            formatter = formatter.precision(Precision.currency(CurrencyUsage.CASH));
        }
        if (precision != null) {
            formatter = formatter.precision(precision);
        }
        if (plus) {
            formatter = formatter.sign(SignDisplay.ALWAYS);
        }
        return formatter.format(new BigDecimal(number)).toString();
    }

    /** "default", "fraction:MIN-MAX" or "significant:MIN-MAX". Returns null for "default". */
    private static Precision precision(Map.Entry<String, String> entry) {
        String value = entry.getValue();
        if (value.equals("default")) {
            return null;
        }
        if (!value.matches("(fraction|significant):[0-9]+-[0-9]+")) {
            throw unknownValue(entry);
        }
        String[] parts = value.split("[:-]");
        int min = Integer.parseInt(parts[1]);
        int max = Integer.parseInt(parts[2]);
        return parts[0].equals("fraction")
                ? Precision.minMaxFraction(min, max)
                : Precision.minMaxSignificantDigits(min, max);
    }

    private static <T> T oneOf(Map.Entry<String, String> entry, Map<String, T> settings) {
        T setting = settings.get(entry.getValue());
        if (setting == null) {
            throw unknownValue(entry);
        }
        return setting;
    }

    private static IllegalArgumentException unknownValue(Map.Entry<String, String> entry) {
        return new IllegalArgumentException(
                "No ICU4J setting for the value "
                        + entry.getValue()
                        + " of the Input Set "
                        + entry.getKey());
    }
}
