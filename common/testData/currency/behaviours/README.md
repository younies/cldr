# Behaviours of TR35 Currency Formatting (draft)

These files list the behaviours of currency formatting in UTS #35, with test inputs and expected values for the testable ones.

The behaviours and the test inputs are the output of one run of the LLM prompt in the design page [Behaviour-Based Test Generation for CLDR Conformance Tests](../../../../docs/site/development/development-process/design-proposals/behaviour-based-test-generation.md), with the source `docs/ldml/tr35-numbers.md` and the scope `formatting a currency amount`. They are not edited by hand. The comments and statuses in `flagged.tsv` are written by AI. No person has reviewed these files yet.

| File | Content |
|---|---|
| `behaviours.json` | Every spec piece and behaviour: status, spec quote, reason, and test inputs |
| `behaviours.tsv` | The test inputs as a table: one line per test case, with its behaviour ID, the ICU4J value, a comment and a status |
| `flagged.tsv` | The test cases whose status is not `ok`, with their comment and status |

- `spec.commit` in the JSON file is the CLDR commit of the spec text and the data that the run read.
- An empty input in a TSV file means that the spec piece of that behaviour does not use the input.

## Expected Values

`GenerateCurrencyBehaviourTestData` formats each line of `behaviours.tsv` with ICU4J and writes three columns at the end of the line:

| Column | Content |
|---|---|
| `expected` | The value that ICU4J gives |
| `ai_comment` | If the status is not `ok`: what ICU4J does, and what the behaviour asks for |
| `status` | How the ICU4J value stands against the behaviour |

| Status | Meaning |
|---|---|
| `ok` | The ICU4J value follows the behaviour. |
| `not_implemented` | ICU4J has no API for the input, so the line has no value. |
| `implementation_issue` | The ICU4J value does not follow the behaviour. |
| `spec_unclear` | The ICU4J value differs from the behaviour, and the spec allows both or can be read both ways. |

Only a value with the status `ok` is an expected value for a test. A test compares its result with that value exactly, with any BiDi marks and no-break spaces.

The values in this folder are from ICU4J 79.1, which has the data of CLDR 49. To write them again, run from the repository root:

```bash
mvn compile exec:java -Dexec.mainClass="org.unicode.cldr.tool.GenerateCurrencyBehaviourTestData" -pl tools/cldr-code
```

## Comments and Statuses

A line gets the status `ok`, unless it is also in `flagged.tsv`. That file has the input columns of `behaviours.tsv`, then `icu4j` (the value that ICU4J gives), `ai_comment` and `status`. To change a comment or a status, change it there and run the tool again.

The tool stops if ICU4J no longer gives the value in `icu4j`, so a comment cannot go out of date unnoticed.

## ICU4J Settings

The tool maps each Input Set to one ICU4J setting. It stops at an Input Set or a value that is not in this table.

| Input Set | ICU4J setting |
|---|---|
| `locale` | The locale of the formatter |
| `locale_keyword_cf`, `locale_keyword_nu` | The `-u-cf-` and `-u-nu-` keywords of that locale |
| `currency` | `unit(Currency)` |
| `currency_display` | `unitWidth`: `symbol` is `SHORT`, `symbolNarrow` is `NARROW`, `code` is `ISO_CODE`, `name` is `FULL_NAME`, `noCurrency` is `HIDDEN` |
| `format_length` | `short` is `Notation.compactShort()` |
| `currency_usage` | `cash` is `Precision.currency(CurrencyUsage.CASH)` |
| `precision` | `fraction:1-2` is `Precision.minMaxFraction(1, 2)`, and `significant:1-2` is `Precision.minMaxSignificantDigits(1, 2)` |
| `explicit_plus` | `yes` is `SignDisplay.ALWAYS` |
| `append_iso` | None: ICU4J has no API for it |
| `number` | The amount, as a `BigDecimal` |
