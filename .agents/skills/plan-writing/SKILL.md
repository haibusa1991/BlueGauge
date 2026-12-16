---
name: plan-writing
description: Write or revise a Markdown implementation plan before editing code. Use for feature work, fixes, and other code changes to confirm scope, preserve the user's edits, and separate plan approval from code review.
---

# Plan writing

## Before changing code

1. Read the user's latest instructions, the ticket and its discussion when one is named, and the repository guidance. Check the working tree and the relevant code and contracts. Carry forward accepted corrections from the conversation.
2. Identify the authorised scope and the existing behaviour to retain. Verify the request and response shape when the plan relies on an existing API. Keep calculations and other responsibilities in the layer that owns them. Record any acceptance criteria the current contract cannot support and obtain approval before expanding scope.
3. Save a Markdown plan under `docs/` unless the user specifies another location. Use the repository's existing convention, such as `docs/plans/<ticket>.md`. Include the source issue, acceptance criteria, in-scope files or entry points, implementation steps in dependency order, behaviour for missing data or failed requests where relevant, and how to verify the result. Name specific paths, symbols, and fields so another coding agent can follow the plan. Mark material assumptions or open decisions.
4. Present the plan and wait for explicit sign-off before writing implementation code. Treat an instruction to implement the presented plan as approval. Reuse an approved plan that covers the current request. When feedback changes the scope, revise the affected parts and resolve the new scope before coding.

## After plan approval

- Make the smallest edits that satisfy the approved scope. Treat user edits and removals as authoritative. Change user-modified content only where explicitly requested. Preserve their wording, visual hierarchy, field order and other choices outside the request. Re-read the current file before editing. Remove only code confirmed to be unused when cleanup is requested.
- Build and verify behaviour manually as appropriate. Report changed files, results and any acceptance criteria the available data cannot demonstrate. Distinguish existing failures from changes introduced by the work when you can verify the baseline.
- Stop for code review before writing or updating automated tests, test fixtures or test configuration. Start that phase after the user reviews the implementation and authorises test work. Keep the tests in a separate section of the plan so the approval sequence is clear.

