---
title: Behaviour-Based Test Generation for CLDR Conformance Tests
---

# Behaviour-Based Test Generation for CLDR Conformance Tests

|   |   |
|---|---|
| Author | Younies Mahmoud |
| Date | 2026-12-24 |
| Status | Draft |
| Bugs | [CLDR-19925](https://unicode-org.atlassian.net/browse/CLDR-19925) |

## Problem

We want conformance test data for number formatting (UTS #35) that does three things:

1. **Covers the spec.** We can verify that every part of the spec has test data, and list the parts that have none yet.
2. **Shows what tests what.** For each rule of the spec, we can point to the test data that supports it.
3. **Stays accurate.** We can tell when a test case no longer tests its rule, for example after a change in the CLDR data.

This page designs the first part: each behaviour that the spec states gets a set of inputs, with their expected values, that tests it. Currency formatting is the first category.

## Definitions

- **Behaviour**: one rule of the spec, stated in plain English. It is the smallest part of the spec that needs its own test.
- **Smallest Linkable Spec Piece**: the smallest section of UTS #35 with its own stable heading anchor. Its ID is the TR35 file and anchor, such as [`tr35-numbers.md#currencydecimal`](https://github.com/unicode-org/cldr/blob/main/docs/ldml/tr35-numbers.md#currencydecimal).
- **Input Set**: a set of input values that cannot be used together. One formatting call uses exactly one of them. For example, the unit width is `long`, `short` or `narrow`, never two at once.

An Input Set has one of three types:

| Type | Meaning | Example |
|---|---|---|
| `limited` | A short, fixed list of values | The unit width: `long`, `short`, `narrow` |
| `long` | A finite list with many values | Locales, currencies, units |
| `infinite` | No end to the values | The input number |

## What the LLM Does

An LLM reads the spec, one Smallest Linkable Spec Piece at a time, and gives us:

1. The Behaviours of the piece.
2. The Input Sets that they depend on, with their types.
3. A status for each Behaviour.
4. For each testable Behaviour, a minimal subset of the Cartesian product of its Input Sets that tests it.

| Status | Meaning |
|---|---|
| `testable` | At least one combination of input values shows whether an implementation follows it. |
| `untestable` | No combination can show it: the output never shows it, or no CLDR data uses it. |
| `needs_review` | The LLM cannot decide: the spec text is ambiguous or contradicts another piece. |

A subset tests a Behaviour if an implementation that breaks the rule gives a different output for at least one combination. It is minimal if removing any combination leaves a case untested.

The LLM does not write expected values. A tool adds them later, as the section Expected Values describes.

## Output

The LLM writes two files. For currency formatting they go in `common/testData/currency/behaviours/`:

| File | Content |
|---|---|
| `behaviours.json` | Every piece and Behaviour: status, spec quote, reason, and test inputs |
| `behaviours.tsv` | The test inputs as a table: one line per test case, with its Behaviour ID |

- A Behaviour ID is the anchor of its piece, two underscores, and a short name: `currencydecimal__locale_override`.
- Each Behaviour has the exact spec text (`quote`) and the CLDR data behind its inputs (`reason`). A reviewer or a script can check both against the spec and the data.
- The TSV file is the one that gets the expected values.
- The files are in a subfolder because the currency test data generator deletes every `.tsv` file in `common/testData/currency/` before it writes its own.

## Expected Values

A tool formats each line of the TSV file with ICU4J, and adds three columns:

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

An AI compares each ICU4J value with its behaviour, picks the status, and writes the comment. Only a value with the status `ok` is an expected value for a test.

## The Prompt

The engineer fills in the two blanks at the top of the prompt, `Source` and `Scope`. For currency formatting they are `docs/ldml/tr35-numbers.md` and `formatting a currency amount`.

```text
You are an expert internationalization engineer. Read the parts of UTS #35 (TR35) that are in the scope below, and turn them into a list of behaviours that we can test.

Source: [set by the engineer: the TR35 file, such as docs/ldml/tr35-numbers.md] in https://github.com/unicode-org/cldr (branch main)
Scope: [set by the engineer: the operation, such as formatting a currency amount, or units formatting]

# Definitions

- Behaviour: one rule of the spec, stated in plain English. It is the smallest part of the spec that needs its own test.
- Smallest Linkable Spec Piece: the smallest section of UTS #35 with its own stable heading anchor. Its ID is the TR35 file and anchor, such as tr35-numbers.md#currencydecimal.
- Input Set: a set of input values that cannot be used together. One formatting call uses exactly one of them. For example, the unit width is long, short or narrow, never two at once. An Input Set has one of three types:
  - limited: a short, fixed list of values, such as the unit width (long, short, narrow).
  - long: a finite list with many values, such as locales, currencies or units.
  - infinite: no end to the values, such as the input number.

# Tasks

1. For each Smallest Linkable Spec Piece in the scope, extract all the Behaviours and all the Input Sets they depend on.
2. Give each Behaviour one status:
   - testable: at least one combination of input values shows whether an implementation follows it.
   - untestable: no combination of input values can show it. Say why: the formatted output never shows it, or no CLDR data uses it today.
   - needs_review: you cannot decide, because the spec text is ambiguous or contradicts another piece. Say what is unclear.
3. For each testable Behaviour, give a minimal subset of the Cartesian product of its Input Sets that tests it.
4. Write the result as a JSON file, and then write the test inputs of that file as a TSV file.

# Rules

- Use only the spec text and the CLDR data. Do not fill gaps with what ICU or another library does.
- Read the prose, lists, tables and DTD rules of each piece. Copy the exact spec text of each Behaviour into "quote".
- Write one rule per Behaviour. "If X is specified, use X; otherwise use Y" is two Behaviours.
- A subset tests a Behaviour if an implementation that breaks the rule gives a different output for at least one combination.
- A subset is minimal if removing any combination leaves a case untested. Add a combination for each input value that uses another pattern or other data.
- Check the CLDR data before you pick a value of a long Input Set, such as a locale, and name that data in "reason". If you cannot open the data, write "data not checked" in "reason".
- Do not write expected outputs. We generate them separately.
- Keep a piece that has no Behaviours, with an empty list, so we can see that you read it.

# Output

Write two files and no other text: behaviours.json first, then behaviours.tsv. If you cannot write files, return each file in its own code block, with the file name on the line before it.

## behaviours.json

One valid JSON file with every piece and every Behaviour.

- Define each Input Set once at the top, and refer to it by its ID.
- A limited Input Set lists all its values. A long or infinite one has a description instead.
- A Behaviour ID is the anchor, two underscores, and a short name of 1 to 3 words: currencydecimal__locale_override.
- Each entry in "test_inputs" has one value for every Input Set of its piece.
- Write numbers as strings, so that "1.50" keeps its last zero.
- "commit" is the CLDR commit that you read.

This example, from currency formatting, shows the shape with one piece:

{
  "spec": {
    "file": "docs/ldml/tr35-numbers.md",
    "commit": "04675a3035"
  },
  "input_sets": [
    {"id": "currency_display", "type": "limited", "values": ["symbol", "symbolNarrow", "code", "name"]},
    {"id": "locale", "type": "long", "description": "CLDR locales"},
    {"id": "currency", "type": "long", "description": "ISO 4217 currency codes"},
    {"id": "format_length", "type": "limited", "values": ["standard", "short"]},
    {"id": "number", "type": "infinite", "description": "The amount to format"}
  ],
  "spec_pieces": [
    {
      "id": "tr35-numbers.md#currencydecimal",
      "input_sets": ["currency_display", "locale", "currency", "format_length", "number"],
      "behaviours": [
        {
          "id": "currencydecimal__locale_override",
          "behaviour": "If the locale has currencyDecimal, currency formatting uses it as the decimal separator.",
          "quote": "If specified, then for currency formatting/parsing this is used as the decimal separator instead of using the regular decimal separator",
          "status": "testable",
          "reason": "In fr_CH, currencyDecimal is '.' and the regular decimal separator is ','.",
          "test_inputs": [
            {"currency_display": "symbol", "locale": "fr_CH", "currency": "CHF", "format_length": "standard", "number": "12.5"},
            {"currency_display": "symbol", "locale": "fr_CH", "currency": "CHF", "format_length": "short", "number": "1200000"},
            {"currency_display": "name", "locale": "fr_CH", "currency": "CHF", "format_length": "standard", "number": "12.5"}
          ]
        },
        {
          "id": "currencydecimal__regular_fallback",
          "behaviour": "If the locale has no currencyDecimal, currency formatting uses the regular decimal separator.",
          "quote": "otherwise, the regular decimal separator is used",
          "status": "testable",
          "reason": "de has no currencyDecimal, and its regular decimal separator is ','.",
          "test_inputs": [
            {"currency_display": "symbol", "locale": "de", "currency": "EUR", "format_length": "standard", "number": "12.5"}
          ]
        },
        {
          "id": "currencydecimal__parsing",
          "behaviour": "If the locale has currencyDecimal, currency parsing uses it as the decimal separator.",
          "quote": "for currency formatting/parsing this is used as the decimal separator",
          "status": "untestable",
          "reason": "This is about parsing. No input of a formatting call can show it.",
          "test_inputs": []
        }
      ]
    }
  ]
}

## behaviours.tsv

The test inputs of behaviours.json as a table. A tool adds the expected output of each line later.

- Write this file last, from the finished JSON file.
- The first line names the columns. It starts with "# behaviour_id", then has the ID of each Input Set, in the order of "input_sets" at the top of the JSON file.
- Every other line is one entry of "test_inputs": the Behaviour ID, then the value for each column. Leave a value empty if the piece does not use that Input Set.
- Put one tab character between columns, so every line has the same number of tabs. Do not put quotes around values.
- Keep the order of the JSON file. A Behaviour without test inputs has no line.

These are the lines for the example above:

# behaviour_id	currency_display	locale	currency	format_length	number
currencydecimal__locale_override	symbol	fr_CH	CHF	standard	12.5
currencydecimal__locale_override	symbol	fr_CH	CHF	short	1200000
currencydecimal__locale_override	name	fr_CH	CHF	standard	12.5
currencydecimal__regular_fallback	symbol	de	EUR	standard	12.5
```

## Open Questions

- **Other parts of the spec.** The prompt reads one TR35 file. Rules for currency formatting in other files are not covered yet, such as the `cf` key (Unicode Currency Format Identifier) in `tr35.md`.
- **Names of the Input Sets.** The LLM names the Input Sets. The existing test data in `common/testData/currency/` uses other column names, such as `currency_format_length` and `input`. The tool that adds the expected values needs one set of names.
