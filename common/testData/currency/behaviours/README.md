# Behaviours of TR35 Currency Formatting (draft)

These files list the behaviours of currency formatting in UTS #35, with test inputs for the testable ones.

They are the output of one run of the LLM prompt in the design page [Behaviour-Based Test Generation for CLDR Conformance Tests](../../../../docs/site/development/development-process/design-proposals/behaviour-based-test-generation.md), with the source `docs/ldml/tr35-numbers.md` and the scope `formatting a currency amount`. They are not edited by hand, and no person has reviewed them yet.

| File | Content |
|---|---|
| `behaviours.json` | Every spec piece and behaviour: status, spec quote, reason, and test inputs |
| `behaviours.tsv` | The test inputs as a table: one line per test case, with its behaviour ID |

- `spec.commit` in the JSON file is the CLDR commit of the spec text and the data that the run read.
- The files have no expected values yet.
- An empty value in the TSV file means that the spec piece of that behaviour does not use the input.
