# Frontend development rules

## Architecture

Follow this dependency direction: `Views → Molecules and atoms → Composables → Services → Backend`.

- **Views** compose molecules and define the page layout.
- **Molecules and atoms** render UI and forward user interactions to composables. Each molecule and atom exposes a typed props interface that describes its expected inputs, including the shape of any objects it receives.
- **Composables** own feature logic and state. They make requests through services and handle retries and debouncing where needed. Keep feature logic in composables so views, molecules, and atoms remain presentation-focused.
- **Services** connect to the backend and define its API contracts, including request and response types.

## Implementation

1. Look for an existing service, composable, or component before creating one. Reuse it when it meets the feature's needs.
2. Prefer an existing library or built-in feature over a custom implementation.
3. Choose the simplest solution that meets the requirements with the least new code. Omit code the solution can work without.
4. Add tests for every feature that validate its expected behavior.
5. Consult the user when unsure about the implementation approach or component structure.
6. Write explicit, descriptive code. Expand dense one-liners when separate steps make the code easier to read.
7. Use blank lines to separate logical blocks of code.
8. Add comments only when the code's purpose or behavior is hard to infer. Explain how the code is intended to work at a high level. Omit comments that restate individual operations, such as `i++; // Increase i by one`.
