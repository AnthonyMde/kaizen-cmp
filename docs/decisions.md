# Decisions

The structural choices in force — what was chosen, why, and sometimes what would reopen it — then
the points still open. The rules themselves live in `CLAUDE.md` and `.claude/rules/`; this file
only says why they hold. **Never settle an open point in passing: raise it.**

## Product

- **A true kaizen is a challenge that never had a life** (`maxLives == 0`), and lives can only be
  raised: never missing a day is the only real kaizen, and lives were added to make it accessible.
  Having had one says that at some point the person did not commit to the real one. If lives could be
  lowered, anyone would take 12 and go back to 0 on the last day.
- **The app never says "true kaizen"**, in any language: it would call the other one a false one. The
  difference is felt instead: at creation, only the challenge without lives is named "Kaizen", and it
  carries a small mountain all year, with no word and no legend.

## Structure

- **One shared module, boundaries as packages**: the app is small, and each module compiles a
  klib per target. Reopen when a boundary must be enforced by the compiler: the feature becomes a
  module.
- **`androidApp` holds only the Android entry point**: AGP 9 forbids `com.android.application` on
  a multiplatform module, so `composeApp` is a KMP library. No convention plugins: with one shared
  module there is no configuration to share.
- **The app runs on an in-memory backend, with no Firebase code**: Firebase is being left, so a
  data layer for it would be written to be thrown away. The fakes also let a debug menu force
  offline, errors, latency and empty lists. Accepted: `develop` can't be published until the next
  backend exists.
- **The front rules come from whitelabel-kmp**, adapted to one module and one brand: same screen,
  ViewModel and data layer shape, so the same habits apply across both projects.
- **Use cases only, no `*Service` classes**: a service grouping several operations ends up holding
  UI state, blurring domain and presentation. A use case does one thing; state belongs to the
  ViewModel or a store.
- **Failures are `KResult`/`KError` values, not exceptions**: an exception crossing layers hides
  which failures a caller must handle. Loading is a UI state, so it stays out of the domain.
- **Navigation 3**: each feature exposes its entries and exit lambdas, which keeps features
  independent.
- **The session decides the root of the stack**: `App()` observes it and resets the stack, rather
  than each screen navigating after a sign-in or a sign-out. A session lost anywhere leads to
  sign-in with no code in the screen.
- **A multi-screen flow shares its draft through a feature store, not a shared ViewModel**:
  Navigation 3 has no API for it, only a recipe (a custom `NavEntryDecorator`) whose multiplatform
  support is unverified. Sign-in and sign-up share their email the same way. Reopen for a draft that
  must survive process death.
- **No design-system facade over Material 3**: one brand, so a facade would have no second
  consumer. Material 3 is themed with the Kaizen charter instead.
- **Tests only pin a trap**: the app is small and changes are verified by the procedure in
  `CLAUDE.md`. The challenge rules qualify, since a mistake there costs a user their year without
  anything showing on screen.
- **Koin stays, and there is no storage library yet**: nothing is persisted. DataStore is the
  choice once something needs storing.

## Open points

- **Backend**: what replaces Firebase is open, sign-in included. The repository interfaces are its
  specification. One gap to close then: `createChallenge` needs an id chosen by the app, or a retry
  after a timeout creates a second one.
- **Offline cache**: what to store and how to sync it depends on the next backend, so there is no
  local database until then.
- **Crash reporting**: Crashlytics left with Firebase; a replacement is needed before the next
  release.
- **Kaizen charter**: every Material 3 color, shape and typography value, and the dark theme,
  must come from the charter. Blocked by the design refresh; until then the current palette stays,
  light only.
- **Push notifications**: friend requests received and an evening reminder are wanted, and come with
  the next backend. What sends them and when the permission is asked are open.
