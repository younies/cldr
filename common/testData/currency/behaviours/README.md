# Behaviours of TR35 Currency Formatting (draft)

These files list the behaviours of currency formatting in UTS #35, with test inputs and expected values for the testable ones.

The behaviours and the test inputs are the output of one run of the LLM prompt in the design page [Behaviour-Based Test Generation for CLDR Conformance Tests](../../../../docs/site/development/development-process/design-proposals/behaviour-based-test-generation.md), with the source `docs/ldml/tr35-numbers.md` and the scope `formatting a currency amount`. They are not edited by hand. The reasons in `waiting.tsv` are written by AI. No person has reviewed these files yet.

| File | Content |
|---|---|
| `behaviours.json` | Every spec piece and behaviour: status, spec quote, reason, and test inputs |
| `behaviours.tsv` | The test inputs as a table: one line per test case, with its behaviour ID and its expected value |
| `waiting.tsv` | The test cases that have no expected value yet, with the reason |

- `spec.commit` in the JSON file is the CLDR commit of the spec text and the data that the run read.
- An empty value in the TSV file means that the spec piece of that behaviour does not use the input.

## Expected Values

`GenerateCurrencyBehaviourTestData` formats each line of `behaviours.tsv` with ICU4J and writes the result in the column `expected`. The values in this folder are from ICU4J 79.1, which has the data of CLDR 49. To write them again, run from the repository root:

```bash
mvn compile exec:java -Dexec.mainClass="org.unicode.cldr.tool.GenerateCurrencyBehaviourTestData" -pl tools/cldr-code
```

A test compares its result with the expected value exactly, with any BiDi marks and no-break spaces.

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

## Test Cases That Wait

A line of `behaviours.tsv` that is also in `waiting.tsv` has no expected value. ICU4J has no value for it, or its value does not follow the behaviour. The line waits for a second source of expected values.

`waiting.tsv` has the columns of `behaviours.tsv`, then `icu4j` (the value that ICU4J gives) and `reason`. The tool stops if ICU4J no longer gives that value, so the list cannot go out of date unnoticed.
