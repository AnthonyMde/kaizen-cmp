# feature — features, screens and ViewModels

Applies to every `feature/<name>/` package and to the screens of `app/`.

## Packages

- **A feature's API exposes behavior options, never the identity of its caller**: a route field
  says what the flow does, never `fromHome` or a screen name.
- **`ui/` is flat for a single screen, one `ui/<screen>/` per screen once there are several.**
- **A form's validation is presentation**, next to its screen (`ui/<screen>/XFormValidation.kt`):
  a pure function of the fields returning plain data (per-field errors), never `KResult`, no use
  case, no Koin, called on the fields' current text and never stored.
- **A flow spanning several screens shares its draft through a store internal to the feature, one
  per flow.** Each step keeps its own route, ViewModel and converter and `combine`s the store's
  flow; the store holds the draft only, logic stays in the ViewModels. The store is cleared when
  the flow starts and after submission (it is a Koin `single`: a previous draft would reappear).
  After process death the store is empty while Navigation 3 restores the step: a step finding no
  draft returns to the first one.

## Navigation

- **Navigation belongs to the UI layer**: no ViewModel knows a destination or receives a
  `Navigator`. One exception, `AppViewModel`, which gives the root of the stack.
- **No screen navigates on a session change** (sign-in, sign-out, profile created, account
  deleted): `SessionRepository.session` changes, and `App()` resets the stack.
- **A feature's entries expose exits as named output lambdas** that `App()` translates; every back
  and the moves between the feature's own screens use the `Navigator` it receives. No bare
  `backStack.add(…)` in an entry.
- **Every route is a subtype of its feature's sealed `XRoute`**, which registers it for the back
  stack: a route outside it compiles, then crashes the first time the app goes to the background.

## ViewModel

- **One `StateFlow<XUiState>` named `uiState` + `onAction(XAction)`**, plus for one-shots
  `events: Flow<XEvent>` over a private `Channel<XEvent>(BUFFERED)` — semantic
  (`CreateChallengeEvent.Created`), never a route. `XUiState` is renderable state only: no "a
  thing happened" flag.
- **Raw state in an `internal XViewModelState`, display state from the converter**: a stateless
  `XUiStateConverter` in the screen's package, bound `factoryOf`, required constructor parameter
  named `uiStateConverter`, entry point `toUiState`, its result exposed untouched. It picks every
  user-facing string as a `UiText`, computes every derived flag and row, owns every `when` over
  `KError`, and builds event messages. That `when` names only the errors with their own text; its
  `else` is `error.toUiText()`.
- **States that exclude each other are one type, never several booleans**: an `enum`, `sealed`
  once a state carries data, whose values name what the screen shows.
- **State a store or repository owns is never copied into the raw state**: `combine` its flow into
  the converter. A copy lags its source.
- **The upstream of `uiState` only observes, with no side effect**: it restarts each time the
  screen comes back after the `WhileSubscribed` timeout. A fetch or refresh runs from `init` or an
  action, never from `onStart`.
- **Derived state goes through `stateInWhileSubscribed`**, never a hand-rolled `stateIn`. A
  decision reads the raw state, never `uiState.value` (it can lag its sources).
- **A text field's text lives in a `TextFieldState` the ViewModel owns**, never in the raw state:
  `snapshotFlow { it.text.toString() }` feeds the converter. A form of a single screen whose loss
  would annoy the user saves its fields in `SavedStateHandle`.
- **No defaulted constructor parameter on a `viewModelOf`-bound ViewModel**: Koin binds defaults
  too, and a collaborator no module declares crashes the screen on first open.

## Loading and errors

- **A screen always shows what it has.** A failure or a refresh in progress is a local signal —
  `OfflineBanner`, an inline error row, the pull-to-refresh indicator, a placeholder in the
  missing part only — never a replacement of the screen.
- **State splits by independently loaded part, not for the whole screen**: a section with its own
  source has its own sealed type.
- **A full-screen loading or failure state is the exception**: only when the screen has strictly
  nothing to show and cannot work (a deleted challenge opened from a link, a first load with no
  cache). It carries a "why" comment.
- **A lasting signal is state** (the banner stays while the cause lasts); **a submitted action's
  failure is a one-shot `XEvent.ShowError(UiText)`** the wrapper shows through
  `LocalMessageHostState`; a field's validation error is inline state under its field.
- **An action whose success leaves the screen keeps its loading state on**: a dialog stays
  clickable during the transition, and a second tap would submit again.
- **An observed `Flow<KResult<T>>` can fail after a success** (the network goes away): the
  ViewModel turns it into a `Flow<Observed<T>>` with `toObserved()`, once, in a property, and the
  converter receives the `Observed`. Without it the screen empties itself.

## Screen

- **`XScreen.kt`, two layers.** A public wrapper — output lambdas, `modifier`,
  `viewModel = koinViewModel()` as a default — carrying the event collect
  (`CollectAsEventWithLifecycle`), lifecycle effects and the action dispatcher. Then a stateless
  `internal XContent(state, onAction, modifier)` that never touches Koin.
- **Below the wrapper, a composable takes the slice of state it displays** (its own `@Immutable`
  type), the single `onAction` and `modifier` — never the whole `XUiState`, which would recompose
  it on every change and tie it to one screen.
- **`XAction` is the full interaction vocabulary**, typing aside. The wrapper intercepts its own
  (`BackClicked -> onBack()`); the ViewModel's `when` stays exhaustive with one no-op branch for
  them. Once the ViewModel does anything for an action, the wrapper stops intercepting it and its
  navigation comes back as an `XEvent`.
- **A screen holds no logic**: it maps no value, computes no condition, handles no error. It owns
  static copy only; an `if` reads a flag the converter built. A platform call that can fail
  (`LocalUriHandler`) keeps its `try`/`catch` in the wrapper, whose `catch` only sends an
  `XAction.…Failed`.
- **`XUiState` and every nested type are `@Immutable`, collections `ImmutableList`**: the converter
  rebuilds lists on every emission, and a plain `List` would then never skip.
- **Component placement follows reuse, then size**: used by one screen → `private` in its
  `XScreen.kt`, unless it passes about 100 lines with what only it uses — then its own file in the
  screen's package. Used by a second feature → `core/designsystem`. Never ahead of the need.
- **`App()` limits the width on large screens, nothing else**: each screen paints its own
  background and applies its own safe areas.
- **A screen of long text applies the bottom safe area inside its scroll**; a form keeps it
  around, or a field hidden under the keyboard never scrolls up.
- **Every component and screen has a light preview** (`private`, at the end of the file; a screen
  previews its `XContent`), in `PreviewTheme`. Dark previews come with the dark theme.

## Files and comments

- **A screen = `XScreen.kt` + `XViewModel.kt` + `XUiStateConverter.kt`.** `XViewModel.kt` holds
  the ViewModel, its raw state, then one final `// region` with `XUiState`, `XAction` and `XEvent`.
  Never a separate `XUiState.kt`, `XAction.kt` or `XEvent.kt`.
- **No comment on a converter, no class or property comment on `XUiState`/`XViewModel`**: rename
  an unclear property instead.
