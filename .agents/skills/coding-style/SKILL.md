---
name: coding-style
description: Apply BlueGauge's coding preferences when writing, refactoring, or reviewing Java code in this repository.
---

# BlueGauge coding style

## Scope and structure

- Make the requested change in the requested files. Remove dead code and unused imports in the code you refactor. Keep validation, fallback, recovery, and diagnostics tied to actual inputs or stated requirements.
- Keep a short workflow together when a reader can follow it in one place. Extract a method or class when it gives a meaningful operation a name, removes duplication, or separates a real responsibility.
- Create configured converter and processor instances. Prefer instance methods for operations that use those dependencies. Static constants and small stateless utilities are fine. Omit empty private constructors added solely to prevent instantiation.

## Readability

- Leave an empty line between logical blocks. Remove comments that narrate the code. Keep comments that explain a decision or a real input quirk.
- Prefer streams for filtering, matching, and transforming collections. Use readable predicates and method references. Split fluent chains across lines when that makes the steps easier to scan.
- Avoid nested `if` statements and nested `for` loops. Use guard clauses to keep the main path flat. Use a straightforward loop when processing advances a cursor, manages a resource per item, or depends on the previous iteration.
- Prefer fewer moving parts over fewer lines. Expand a dense expression or lambda when the expanded form reads more clearly.

## Tests

- Keep existing tests as written during a refactor. Investigate failures as possible regressions. Update expectations only for behavior changes the user requested and test edits they authorized.
- Assert observable results such as SQL, input selection, ordering, and where a batch stops. Assert specific exit codes or logging details only when they are part of the requested behavior.
- Reuse bundled real bulletin samples for parser tests. Keep tests independent of local download directories and external files.
