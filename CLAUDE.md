# CLAUDE.md

## Language

- **English**: everything committed to the repo — code, comments, KDoc, commit messages, **PR
  titles** (they reuse the conventional commit and serve as the merge commit message), and `docs/`.
- **French**: everything meant for humans on GitHub that isn't committed — **PR descriptions**,
  reviews, inline comments, issue comments.
- **Chat**: match the user's language.

## Before changing code

Before any code change, ask whether the request leaves a question whose answer would change what
you write — an unclear scope, an unspecified UX state, a trade-off the user should own, an open
point. If it does, ask the user and settle it before writing code, one question at a time, each
with your recommended answer; if not, proceed. Never ask what the code, these guides, or a
sensible default already answer.

## Project status

Kaizen: one-year daily challenges shared with friends. Compose Multiplatform app (Android, iOS):
shared code in `composeApp/` (a KMP library), Android entry point in `androidApp/`, iOS entry
point in `iosApp/`. Firebase backend (Auth, Firestore, Cloud Functions in TypeScript in
`functions/`).

- **The front is being rewritten in one go.** These guides describe the target, not the current
  code: today's code (`Resource`, `*Service` classes, Navigation 2, layer-first packages, logic in
  screens) is legacy and **never a model** — new code follows the guides even when the file next
  to it does not. The new app lives in `app/`, `core/` and `feature/`. The legacy one is every
  other package, plus `app/feedback/`: it still compiles but nothing launches it, and it stays
  read-only until the end, as the reference for behavior. Never import it.
- **No Firebase in new code**: the backend will be replaced after the front. Until then each
  repository interface is implemented by an in-memory fake (`InMemoryXRepository`, in the
  feature's `data/`), and `functions/` is frozen. A domain model or `KError` never mirrors a
  Firebase shape: these contracts are the specification of the next backend.
- **No users yet**: no backward compatibility, no data migration. Delete this bullet at the first
  public release.

## Guides and docs

`.claude/rules/feature.md` holds the feature, screen and ViewModel rules. `docs/decisions.md`
says why the structure is what it is and lists the open points — read the matching entry before
changing a package boundary, a layer edge or a library, and **never settle an open point in
passing; flag it**. Code cites one as `TODO(open decision: <name>)`.

Every edit of these files follows these rules:

- **A guide holds only what an agent can't read from the code and would get wrong**: traps,
  workarounds, platform quirks, deliberate deviations, the "why" that stops a well-meaning
  simplification. Never what the code or another guide already says (layouts, class lists).
- **Specific goes in a comment, global in a guide**: a trap tied to one code site is a "why"
  comment there; one spanning several sites goes in the guide of the area.
- **A committed guide never requires a tool missing from the repo** (a local skill, a personal
  config): it describes the expected behavior.
- **Rationalize the whole guide, not just the added line** — a guide never only grows. One trap =
  one bullet, bold-led.
- **`docs/` never holds plans, reviews or specs**: they live in the PR or the chat.
- **A decision entry is one bold-led bullet, about four lines**: the choice, why, and what reopens
  it when an identified alternative would then win. A settled open point becomes a decision entry
  in the same PR.

## Commands

```bash
./gradlew :androidApp:assembleDebug
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
./gradlew :composeApp:testAndroidHostTest
# The only check of the Swift side; its pre-build phase rebuilds the Kotlin framework. ARCHS:
# there is no iosX64 target, and the generic destination also builds x86_64.
xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' ARCHS=arm64 build
npm --prefix functions run build
npm --prefix functions test
```

- **Never run two Gradle builds at once on one machine** (lock contention).
- **Firebase configs are git-ignored**, and still needed to build although the app no longer
  needs Firebase to launch: without `androidApp/google-services.json` a debug build only warns but a
  release build refuses to start, and Xcode's resources phase copies
  `iosApp/iosApp/GoogleService-Info.plist`. `keystore.properties` (root, `storeFile` relative to
  the root) is needed for release only.
- **AGP 9 forbids `com.android.application` on a multiplatform module**: `composeApp` declares
  Android through `kotlin { android { … } }`, never `androidTarget {}`; anything needing the app
  (manifest, launcher resources, `Application`, signing) goes in `androidApp`. A KMP library has
  no `BuildConfig`.
- **A green iOS build is not enough after a Compose or Kotlin bump**: Kotlin/Native only warns on a
  symbol a library expects and a newer version removed, then throws at runtime — read the link logs
  for partial-linkage warnings.
- **One Firebase project (`kaizen-cmp`)**: `firebase deploy` goes straight to the only
  environment.
- **Every version and plugin goes through `gradle/libs.versions.toml`**, with the reason of any pin
  in a comment there.

## Verifying a change

Few tests, on purpose: a green run says nothing about a screen. Before calling a change done:

1. **Before editing, inventory every use of what changes** — the symbol, its implementations, its
   Koin bindings, string resources, and for a backend contract the field names on both sides.
   The inventory is the checklist of the change.
2. **Compile both platforms**: Android and the iOS framework. A green Android build says nothing
   about `iosMain`.
3. **Have the diff reviewed by an agent that did not write it**, against the inventory: a missed
   site, a changed signature, a business rule moved, a field renamed on one side only.
4. **When the diff touches UI or navigation, run the affected screens** on a simulator or
   emulator: main path, loading and error states.

**A test exists only to pin a trap**: an edge case hard to understand that would otherwise need
the same comment at every site. Run them after any change to the challenge rules
(`ChallengeRulesTest`), and never edit one to make it pass: ask first. Test doubles are hand-written fakes, never a mocking library.

## Architecture (cross-cutting)

### Packages

One shared module (`composeApp`); boundaries are packages, enforced by nobody — respect them by
hand.

- **`feature/<name>/`** holds `domain/` (repository interfaces, models, use cases), `data/`
  (implementations, DTOs, error mapping — never sees `ui`), `ui/` (never sees `data`), `di/` (the
  only one seeing all three). Its root is the public facade: navigation entries and routes.
- **`core/<area>/`** holds what features share: `common` (`KResult`, `KError`), `designsystem`
  (theme, `UiText`, components used by two features or more), `navigation`, `fakebackend`.
- **`app/`** assembles: `App()`, the back stack, `initKoin`, the debug menu.
- **`core` never imports `feature`; a feature imports another only to compose it or to consume its
  `domain/` contracts**, never its `data/` or `ui/`.

### Errors and data

- **Failures travel as `KResult`/`KError`**: no exception crosses a layer, no implicit
  `runCatching`. A feature's own errors are a sealed `XError : KError` in its `domain/`. A data
  source catches its SDK's exceptions and maps them to `KError`. Loading is never a result: it is
  ViewModel state.
- **An `InMemoryXRepository` answers through `FakeBackend`** (`request`, `observe`): a direct
  answer ignores the conditions the debug menu sets, so its error states can't be checked. Only
  what a real app reads on the device, like the session, answers directly.
- **An `InMemoryXRepository` stores its data by account id** and observes it through
  `sessionRepository.session.flatMapLatest { … }`, answering `CommonError.SessionMissing` when
  `accountId` is `null`: nothing to clear at sign-out, and no account sees another's data.
- **A change sent always completes, even if its screen leaves**: the data layer guarantees it, since
  a ViewModel's scope is cancelled on back and a day just checked would be lost in silence.
- **An observed flow never ends on a failure**: the data layer reconnects by itself and emits
  again. A screen never restarts a collection, so a retry button only repeats a `request`.
- **The time comes from the injected `Clock`**, never `Clock.System`: the debug menu can skip to the
  next day. The time zone is read at each use (`TimeZone.currentSystemDefault()`), never kept: the
  user can travel while the app is alive.
- **`null` signals a failure only when it has a single cause, and the name ends in `OrNull`**.
  Several possible failures take `KResult` or a sealed type.
- **No personal data in logs or Crashlytics** — email, username, challenge content.
- **A data source wraps one backend or SDK; only repositories consume it**, since one operation
  often keeps several sources in step (remote and Room cache). A repository answers questions with
  `KResult`, independent of the UI.
- **A use case is a verb phrase + `UseCase` with a single `operator fun invoke`**; it lives in the
  consuming feature's `domain/`. No `*Service` class grouping several operations.
- **Main-safety belongs to the callee**: whatever blocks switches dispatcher inside itself;
  callers never wrap a call in `withContext`. `Dispatchers.IO` in common code needs
  `import kotlinx.coroutines.IO`, or Native fails on it.

### Theme

- **Material 3 is used directly, no facade** — but every color, shape and typography value must
  come from the Kaizen charter (open point until the design refresh; dark theme included).
- **No `Color(0x…)` outside `core/designsystem`.**

### Strings

- **One file per feature and per language, named after its key prefix**: `feature_friends.xml`
  holds only `feature_friends_…` keys (likewise `core_designsystem.xml`, `app.xml`). All files
  share one `Res`, and a key present in two files builds, then crashes where it is displayed. The
  legacy `Strings.xml` holds the bare prefixes (`friends_`, `account_`…): never use its keys.

### Conventions

- **UX completeness beats diff size**: a missing loading/error/empty state or abrupt navigation is
  a bug. Simplicity means fewer abstractions, never fewer states handled.
- **Names read plainly for a non-native English reader**: explicit, short, common words; each verb
  names its effect (`save` locally, `update` on the backend). A collaborator is named after its
  type (`challengesRepository: ChallengesRepository`), never a role.
- **A function that computes a value starts with a verb, usually `get`**, and takes its inputs as
  parameters. Kotlin idioms stay: a parameterless value is a property, a conversion `toX()`, a
  boolean `is…`/`has…`/`should…`.
- **No function wrapping a one-liner for a single caller; one `if` per product reason**, never
  two reasons `||`-joined.
- **Two or more chained calls after the receiver go one per line**; a blank line separates a run
  of declarations from the action that follows.
- No `!!`, no `lateinit` outside tests. `expect`/`actual` pairs stay in the same package.
- **DI lives in a `di` subpackage**, wiring only. No `createdAtStart`, no I/O-backed `get()` before
  the first frame.
- **A constant serving a type goes in its `companion object`**; one serving a file stays
  top-level and `private`.
- **`Text` sets `maxLines` and `overflow = TextOverflow.Ellipsis`** unless deliberately
  unconstrained.
- **Code self-explains; a comment is the exception**: only a genuine edge case or "why", written
  right above the line it justifies, saying what breaks if the code goes. No section banners, no
  commented-out code, never a comment restating the code.
