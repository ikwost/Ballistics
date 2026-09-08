For user-editable numerical inputs bound to canonical domain state (e.g. muzzle velocity, ballistic coefficient, reference length):
- **Direct Initialization Invariant**: Local mutable text state, tracking keys, and last emitted canonical values MUST be initialized synchronously at composition time:
  ```kotlin
  var textInput by remember(externalResetKey) { mutableStateOf(formatDisplay(initialCanonicalVal)) }
  var lastEmittedCanonical by remember(externalResetKey) { mutableStateOf(initialCanonicalVal) }
  ```
- **Prohibition on Empty Mutation**: NEVER initialize with empty string `""` and mutate state inside a `remember` block. Doing so triggers snapshot race conditions, double recompositions, and renders false validation error states on the first frame.
- **Synchronous Prop Reconciliation**: When external canonical state changes from outside typing (`canonicalValue != lastEmittedCanonical`), reconcile synchronously in the composable body before rendering child components.
- **User Typing Cursor Protection**: When the user actively edits the field, preserve trailing decimal points and active cursor positions by suppressing updates if `canonicalValue == lastEmittedCanonical`.
