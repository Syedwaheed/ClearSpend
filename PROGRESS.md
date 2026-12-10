# ClearSpend Build Progress

Single source of truth for orchestrated build state. Resume from the first
phase not marked "verified".

## Conventions established

- **Branching (changed starting Phase 4):** each phase now gets its own
  `feature/<slug>` branch off `main` (e.g. `feature/transactions`,
  `feature/send-money`), pushed to GitHub at the end of the phase instead of
  committed straight to `main`. The user opens and reviews the PR themselves
  (not the AI) — this project doubles as PR-review practice for interviews,
  so a feature branch + real PR per phase is the point, not a shortcut to
  avoid. Phases 1-3 were committed directly to `main` before this convention
  existed (`a7867bf`, `68f0184`/`4d8a0cd`, `7383b8a`) and are not being
  rewritten; only work from Phase 4 onward uses branches. See
  `BUILD_PROMPTS.md` "How to use" for the exact steps each phase session
  follows.
- **Money:** `BigDecimal` everywhere (never `Double`), GBP minor-unit-safe.
  `Result<D, E>` is `com.edu.core.domain.util.Result`, never `kotlin.Result`.
- **feature:payments:domain**: Phase 1 removed the old `com.edu.feature.send`
  placeholder entirely (no `MyClass.kt`) rather than renaming it in place,
  since there was no real logic yet to preserve. Phase 5 builds it fresh
  under `com.edu.feature.payments.*`.

## Fixes applied after Phase 2 (before starting Phase 3)

The user caught a real architecture-consistency defect in the Phase 2 diff:
`TrueLayerAuthApi` (feature:auth:data) hand-built its own request URL and
rolled its own exception/status-to-`DataError` mapping instead of going
through `core:network`'s shared `safeCall`/`constructRoute` (which every
other new API class, e.g. `TrueLayerUserInfoApi`, correctly used). Its
mapping had also quietly drifted from the shared one (it mapped 400/403/429
to values the shared `responseToResult` didn't even have cases for).

Fixed:
- `core/network/.../HttpClientExt.kt`: `safeCall`/`responseToResult` now take
  an optional `statusOverride: (Int) -> DataError.NetworkError?` so an
  endpoint with genuinely different status semantics (OAuth 400
  `invalid_grant` → UNAUTHORIZED) can say so without a second
  exception-handling implementation. Added the missing 429→TOO_MANY_REQUESTS
  and 413→PAYLOAD_TOO_LARGE cases, a `HttpRequestTimeoutException` →
  REQUEST_TIMEOUT catch, and widened the NO_INTERNET catch to plain
  `java.io.IOException` (not just Ktor's `UnresolvedAddressException`) —
  all three were real gaps in the Phase 1 helper, not just this bug.
- `core/network/.../HttpClientFactory.kt`: `buildUnauthenticatedHttpClient`
  now takes a `baseUrl` and sets `BaseUrlKey` like `buildHttpClient` does, so
  every `HttpClient` in the app — not just the authenticated one — supports
  `constructRoute`.
- `feature/auth/data/.../TrueLayerAuthApi.kt`: rewritten to call the shared
  `safeCall`/`constructRoute` with a `statusOverride`, deleting its
  module-local `postToken`/`toResult` duplicate.
- `AuthDataModule.kt` / `TrueLayerAuthApiTest.kt`: updated for the new
  `buildUnauthenticatedHttpClient(baseUrl, engine)` signature.
- Added tests: 429/413 mapping, `statusOverride` precedence and fallback
  (`core:network`), all existing `TrueLayerAuthApiTest` cases re-verified.
- **CLAUDE.md §2 and §4** and **BUILD_PROMPTS.md Part A** updated with an
  explicit rule: `core:network` is the only place that builds a route or
  maps a Ktor exception/status to `DataError.NetworkError`; a `*:data`
  module extends `core:network` instead of reinventing this, even for an
  endpoint with unusual needs. This rule is now baked into every future
  phase subagent's dispatch prompt (it's in Part A, which every phase
  dispatch includes verbatim) and into this orchestrator's own per-phase
  audit going forward.
- Re-ran `./gradlew clean build test` after the fix: `BUILD SUCCESSFUL in
  1m 55s`, aggregated JUnit XML `tests=226 skipped=0 failures=0 errors=0`
  (222 + the 4 new core:network tests). One earlier run failed at
  `:app:packageDebug` ("IncrementalSplitterRunnable") — retrying just that
  task in isolation succeeded immediately, and a second full `clean build
  test` passed clean, confirming it was a transient packaging/file-lock
  flake (this environment has Android Studio open on the same project),
  not caused by the code change. No commit message/phase number changes:
  this lands as a small follow-up commit on top of Phase 2, since Phase 2
  itself is otherwise sound and already verified.

## Phase Status

| Phase | Status | Commit(s) | Tests | Notes |
|---|---|---|---|---|
| 1 — Foundation | verified | `ca12960` → `a7867bf` → `e926e4f` → `729609b` | 66 tests, 0 failures (`./gradlew build test`, BUILD SUCCESSFUL in 41s) | Built before this orchestration session; re-verified now (build + test rerun, non-negotiable-rules audit rerun, see below). Committed directly to main, not a phase branch. |
| 2 — Auth + app shell | verified | `68f0184`, fix `4d8a0cd` | 226 tests, 0 failures (`./gradlew clean build test`, BUILD SUCCESSFUL in 1m55s) | feature:auth:domain/data/presentation + :app shell (Koin, Navigation3, deep link, biometric, splash). `4d8a0cd` fixes a core:network bypass the user caught in review — see "Fixes applied after Phase 2" below. |
| 3 — Dashboard | verified | `7383b8a` | 603 tests, 0 failures (`./gradlew clean build test`, BUILD SUCCESSFUL in 2m51s) | Home, Accounts, Account Detail, Card + bottom nav. Pulled forward Phase 4's TransactionRepositoryImpl (Home/Account Detail need it). See Phase 3 section below. |
| 4 — Transactions | verified | `d0c2c25` on `feature/transactions` (pushed, PR pending) | 799 tests, 0 failures (`./gradlew clean build test` → transient `:app:packageDebug` flake, rerun `./gradlew build test` → BUILD SUCCESSFUL in 1m 12s) | Screens 12-16 in feature:transactions:presentation + transactions domain use cases. First phase built on its own branch. See Phase 4 section below. |
| 5 — Send Money | verified | `5f87e89`, fixes `572ec34` on `feature/send-money` (merged, PR #5 → `4081a34`) | 1088 JVM/debug unit tests + 22 instrumented, 0 failures | Screens 24-38. Four defects found and fixed during verification, see Phase 5 section below. |
| 6 — Analytics | verified | `da653b8` on `feature/analytics` (pushed, PR pending) | 1308 unit tests + 16 instrumented, 0 failures | Screens 17-20. See Phase 6 section below. |
| 7 — Polish | verified (CI run pending PR) | `1639229` on `feature/polish` (pushed, PR pending) | 1409 unit tests + 75 instrumented, 0 failures | Screens 22-23, hardening, CI, README. See Phase 7 and Final delivery below. |

## Phase 1 — re-verification (this session)

Ran fresh since no PROGRESS.md existed yet to trust blindly:

- `./gradlew build test` → `BUILD SUCCESSFUL in 41s`, 1587 actionable tasks.
- Aggregated JUnit XML across all modules: `tests=66 skipped=0 failures=0 errors=0`.
- Audit grep across `core/`, `feature/`, `app/`: no `Double` for money in
  domain/database/presentation-ui, no `kotlin.Result`, no `.toUi(`, no
  hardcoded `version("...")` outside the catalog, no mixed
  `clearspend.jvm.library` + `clearspend.android.*` in any `:domain` module.
- `Transaction`/`Balance`/`Account` models use `BigDecimal` + `Instant` +
  enums as CLAUDE.md §15 Phase 1 / BUILD_PROMPTS Phase 1 requires.
- `app/src/main` is down to `MainActivity.kt` only — no leftover
  `ui/theme` duplicate, no `CurrencyFormatter.kt`, no `BaseUseCase.kt`.
- `core/presentation/ui` has the full shared-composable set (AccountCard,
  BalanceCard, TransactionRow, AmountText, CategoryIcon,
  ClearSpendBottomNav, LoadingScreen, ErrorScreen, EmptyStateScreen),
  UiStateMachine/MviViewModel, UiMapper + 3 shared mappers, 3 formatters,
  CoreUiModule, with matching test files for each.
- Not independently re-verified: `@Preview` visual match to screenshots
  (no emulator/adb device available in this environment — see "needs
  human" below), and whether the Tink/token-refresh gap-fixes CLAUDE.md §8
  calls for are fully exhaustive (spot-checked `AuthPlugin`/
  `TokenRefreshPlugin`/`EncryptedDataStoreSecureStorage`; they exist and
  have tests, did not re-derive TrueLayer's exact refresh semantics
  line-by-line).

**Verdict: Phase 1 = verified.** Proceeding to Phase 2.

## Needs human

- No Android emulator / connected device detected in this environment
  (`adb devices` not checked yet as of Phase 1 — will check at each
  phase gate going forward). Visual screenshot comparisons rely on
  `@Preview` and Compose UI tests only until a device is available.
- Real TrueLayer sandbox credentials (`TRUELAYER_CLIENT_SECRET`,
  `TRUELAYER_SIGNING_KEY`) are not present in `local.properties` beyond
  `sdk.dir` (per CLAUDE.md §11) — real sandbox OAuth login and real
  sandbox payments cannot be exercised by this orchestrator until those
  are supplied. Phases will use `FakePaymentsApi` / existing scaffolding
  where the gate allows it and note the rest as "needs human".

## Phase 2 — Auth + app shell

Built by a dispatched subagent (general-purpose, opus), then independently
re-verified in this session (fresh `./gradlew clean build test`, aggregated
JUnit XML across all modules, and a non-negotiable-rules grep audit).

- **Build/test (reproduced independently):** `BUILD SUCCESSFUL in 2m 1s`,
  1624 actionable tasks; aggregated test XML `tests=222 skipped=0
  failures=0 errors=0` (up from 66 after Phase 1).
- **Audit (reproduced independently):** no `kotlin.Result`, no `.toUi(`,
  no `Double` on amount/balance/available/current/overdraft fields, no
  ad-hoc `NumberFormat`/`SimpleDateFormat`/`DateTimeFormatter` outside the
  `formatter` package, no cross-feature `projects.feature.*` deps, no
  `Route` leakage into feature modules, no token/secret logging, no
  hardcoded `version("...")` outside the catalog, no `jvm.library` +
  `android.*` mixing in any `:domain` module, no `@Ignore`/no-op
  assertions, no stray TODO/FIXME in changed files.
- **Secrets check:** `git diff` scanned for secret-shaped strings before
  commit — none found. `local.properties` untouched/unstaged.
- **Manual spot-check:** read `ConnectingViewModel.kt` in full — correct
  `MviViewModel` usage, state-restoration handling for an in-flight OAuth
  exchange, pure `reduceUiState`, effects sent from inside the cold flow.
- **What was built:** CLAUDE.md §8 updated to `uk-cs-mock`
  (+`uk-ob-all uk-oauth-all`); `feature:auth:domain` (models, repository
  interfaces, 7 use cases incl. `DetermineStartDestinationUseCase`);
  `feature:auth:data` (AuthApi/TrueLayerAuthApi, token store via Tink,
  `SessionTokenManager`, OAuth URL builder + state generator, bank-provider
  repository); `feature:auth:presentation` (full MVI sets for Onboarding,
  ConnectBank, BankSelection, Connecting, Biometric, with `@Preview`s);
  `:app` (Application/Koin wiring, full `Route` sealed set, Navigation3
  host incl. a bottom-sheet scene strategy for Send, deep-link parsing
  with replay protection, Splash MVI, placeholder screens for
  later-phase tabs); root `README.md`.
- **Screens 01–08:** no emulator/device available in this environment
  (`adb devices` empty, no `emulator` binary) — visual match relies on
  `@Preview` + the Compose UI test (`AuthScreensTest`, compiles but not
  run) rather than a live side-by-side screenshot comparison. Logged as
  "needs human" below, per the orchestration prompt's instruction to
  keep going rather than block the phase on it.
- **Deviations** (subagent's calls, reviewed and accepted as sensible):
  biometric is skipped after silent token refresh (only an UNAUTHORIZED
  refresh failure forces re-auth); OAuth `state` persisted Tink-encrypted
  (survives process death across the Custom Tab) and validated in
  `ValidateAuthRedirectUseCase`, not in `MainActivity`; Custom Tab opens
  from Bank Selection (06), matching DESIGN_SPEC §3's 05→06 order;
  Onboarding "Sign in" routes to Connect Bank (no app account exists);
  Splash always re-runs routing even after restore; biometric greeting
  best-effort fetches `/data/v1/info` and falls back to a plain
  "Welcome back"; light theme forced in `MainActivity`.
- **Left undone (by design, later phases):** Biometric screen reachable
  only once Settings (Phase 7) flips `biometricEnabled`; bottom nav keeps
  Phase 1's full-width style (floating-pill restyle is Phase 3); global
  401→Connect Bank routing is each data screen's job from Phase 3 on;
  sign-out Room-cache clearing is Phase 7; bank-provider list is static
  (fine for sandbox).

## Phase 3 — Dashboard, Accounts, Card, bottom nav

Built by a dispatched subagent (general-purpose, opus), independently
re-verified in this session.

- **Build/test (reproduced independently):** `BUILD SUCCESSFUL in 2m 51s`;
  aggregated JUnit XML `tests=603 skipped=0 failures=0 errors=0` (226→603,
  +377 new).
- **Audit (reproduced independently):** no `kotlin.Result`, no `.toUi(`,
  no `Double` for money fields, no `@Ignore`, no `Route` import in any
  feature module, no hand-built `"https://..."` URLs outside tests, no
  cross-feature `projects.feature.*` deps, no TODO/FIXME in changed files.
- **core:network convention (the thing fixed before this phase) held**:
  read every new `*Api.kt` in feature:accounts/transactions/dashboard:data
  — every one is a one-line `dataHttpClient.get(route = ...)` through the
  shared helper; none hand-builds a URL or a status table. The brief's
  explicit callout of this rule, plus pointing at `TrueLayerUserInfoApi` as
  the reference pattern, worked.
- **Manual spot-check:** read `GetDashboardUseCase.kt` in full — correct
  parallel loading (`async`/`coroutineScope`), accounts failure short-circuits
  and cancels the rest, a 401 anywhere escalates to UNAUTHORIZED, one
  aggregated `Dashboard` returned so the ViewModel emits a single result
  through the sequential MVI queue rather than writing state from multiple
  coroutines. Confirmed Loading/Error/Empty/Offline composables are used in
  the Dashboard/Accounts/AccountDetail/Card screens.
- **Secrets check:** clean, as with Phase 2.
- **What was built:** feature:accounts:data (Accounts/Cards/Info APIs +
  mappers + Room-cached repos), feature:transactions:data (pulled forward:
  TransactionRepositoryImpl), feature:dashboard:data (direct debits/standing
  orders), feature:accounts:domain (net position, balance history, consent
  countdown, account detail, primary card), feature:dashboard:domain
  (greeting, payday, upcoming payments, safe-to-spend, cash flow, pending
  summary, spending-by-category, `GetDashboardUseCase`), full MVI sets for
  Home/Accounts/AccountDetail/Card, a redesigned shared composable set
  (BalanceCard, AccountCard, TransactionRow, floating-pill
  ClearSpendBottomNav, new OfflineBanner/ProviderLogo/DashedBorder), a new
  `core:data` offline-cache policy (`NetworkFirst`), and :app wiring
  (AppModule bindings, nav routes, 401→Connect Bank).
- **Deviations** (subagent's calls, reviewed and accepted as sensible):
  TransactionRepositoryImpl pulled forward from Phase 4 (Home/Account Detail
  need it); direct-debit/standing-order repos live in feature:dashboard:data
  since Home is their first consumer (Bills in Phase 6 reaches them only via
  the shared core:domain interfaces — no feature→feature coupling); card
  utilisation and the two loader use cases moved to **core:domain** (shared
  by Home and Accounts, which can't depend on each other); payday detection
  defined as "a credit from the same payer seen ≥2 times with a weekly/
  fortnightly/monthly gap"; sparkline reconstructed backwards from today's
  balance when `running_balance` is missing; AER shows "—" (not in the API);
  `SyncStatusStorage` added as a new interface rather than extending
  `UserPreferencesStorage` (would have broken 3 Phase-2 test fakes).
  **One worth tracking, not blocking:** `feature:accounts:data`'s new
  `InfoApi`/`TrueLayerInfoApi` and `feature:auth:data`'s existing
  `UserInfoApi`/`TrueLayerUserInfoApi` both independently call
  `GET /data/v1/info` for different purposes (Home greeting vs. biometric
  welcome). Not a dependency-rule violation (each feature:data module is
  self-contained), but worth consolidating in Phase 7 polish if it's easy.
- **Needs human:** emulator comparison of screens 09/10/11/21 against their
  PNGs (nothing beyond `@Preview` has been checked visually); run
  `DashboardScreenTest`/`AccountsScreensTest` on a device; real sandbox
  credentials to confirm actual direct-debit/standing-order status strings
  and frequency codes, which were mapped defensively without real responses.
- **Left undone (by design, later phases):** Transactions/Analytics/Bills/
  Notifications/Settings/Send screens remain placeholders; no pull-to-refresh
  gesture on Home (the reload action exists); Room cache isn't cleared on
  sign-out (Phase 7); `feature/transactions/domain/MyClass.kt` placeholder
  left for Phase 4.

## Phase 4 — Transactions

Built by a dispatched subagent (general-purpose), continuing from an
interrupted earlier run's uncommitted domain work (audited, kept, tests
added). Independently re-verified in this session.

- **Build/test (reproduced independently):** `./gradlew clean build test`
  hit the known `:app:packageDebug` flake (`BUILD FAILED in 1m 40s`, only
  that task); immediate rerun `./gradlew build test` → `BUILD SUCCESSFUL in
  1m 12s`, 1630 actionable tasks; aggregated JUnit XML `tests=799 skipped=0
  failures=0 errors=0` (603→799). Instrumented `TransactionsScreensTest`
  (7 tests) passed on emulator-5554 per the subagent ("OK (7 tests)").
- **Audit (reproduced independently, 67 changed .kt files):** no
  `kotlin.Result`, `.toUi(`, `@Ignore`, `Double`, `Route` in feature
  modules, hand-built URLs, sensitive logging, feature→feature deps, or
  gradle/catalog version changes; `feature:transactions:domain` uses only
  `clearspend.jvm.library`. £ literals appear only in `@Preview` fixtures and
  KDoc. No secrets in the diff; `local.properties` not staged.
- **States:** Transactions has Skeleton/Empty (incl. no search results)/
  Error/Offline + 401→Connect Bank; Detail has Skeleton/Error/Offline +
  401→Connect Bank (no Empty: a single item; not found = Error).
- **Screenshot comparison (emulator-5554, real composables fed through the
  real use cases + mappers by the instrumented test):** 12, 13, 14, 15, 16
  matched by the subagent; orchestrator personally compared 12 (top +
  groups), 15 and 16 against the PNGs: layout, colours, chips, dashed
  pending card, day nets, DD-only "manage in Bills" row all match. Live
  sandbox data not reachable — TrueLayer returns "Invalid redirect_uri"
  (needs human, below).
- **Deviations (accepted):** "Debit card" without •••• last4 (no card number
  on transactions); In/Out/Net summary covers loaded 30-day windows, not the
  whole period; raw domain rows for client-side search/filter held in a
  private ViewModel field, only touched inside sequential `handleAction`
  flows, reloaded after process death (reviewer may want this moved to a
  Room-backed query later); initial load skipped on restore only when
  restored content exists; "Report an issue" shows a "not available yet"
  toast (no spec); Cash rows show "Cash / ATM" per §6; `Transaction.
  providerReference` added (DB v1→v2, destructive fallback, cache only).
- **Watch:** `TransactionsUiState` holds the full loaded list — with "All"
  and many pages it could approach the Bundle size limit.
- **Left undone:** Bills route still a placeholder (Phase 6); no
  pull-to-refresh gesture (Retry/Refresh actions exist).

## Phase 5 — Send Money

The code was already committed and pushed (`5f87e89`) but had no verification
record, so this session ran the VERIFY and FIX steps on it.

- **Fix round 1, lint:** `./gradlew clean build test` → `BUILD FAILED in 2m 55s`,
  `:app:lintDebug` MissingClass on the SDK's `ProcessorActivity`. The SDK was on
  :app's runtime classpath only. Fixed by declaring it in `app/build.gradle.kts`.
  CI did not catch this: it runs `test` and `assembleDebug`, not lint.
- **Fix round 2, found by review and screenshots (each reproduced by a failing
  test first, except the two audit items):**
  - Amount field: with text filled in by a quick-amount chip, Back or restore,
    the next digit went to the FRONT (£50 then "5" gave 550, not 505).
  - Sort code / payee fields: a rejected character stayed on screen although the
    state did not contain it.
  - Success screen was never shown if the accounts reload failed after process
    death, even though the payment had executed.
  - Audit: three `runCatching` calls (`kotlin.Result`) and one `£` string built
    in a Composable.
- **Build/test:** `./gradlew clean build test` hit the known `:app:packageDebug`
  flake (`IncrementalSplitterRunnable`, `BUILD FAILED in 2m 5s`); the rerun
  `./gradlew build test` → `BUILD SUCCESSFUL in 1m 1s`. After the last source
  edit: `BUILD SUCCESSFUL in 5m 19s`, 1641 actionable tasks, JUnit XML
  `tests=1088 skipped=0 failures=0 errors=0`. These ran with the local,
  uncommitted Gradle 9.8.0 wrapper (the repo pins 9.6.1).
- **Clean checkout of `572ec34` with the committed Gradle 9.6.1 wrapper** (no
  `local.properties`): `./gradlew build test` → `BUILD SUCCESSFUL in 2m 29s`,
  1641 actionable tasks executed.
- **Instrumented (headless emulator):** `OK (22 tests)`, 70s. An earlier run on
  an overloaded host took 1019s and failed `s33_executing` with "Failed waiting
  for PixelCopy!"; it passed on a fresh emulator with no code change.
- **Audit:** no Double money, `.toUi(`, `Route` in features, feature → feature
  deps, hardcoded versions, `@Ignore`/TODO, or mixed domain plugins. The only
  new Timber call logs an SDK init exception. `kotlin.Result` hits fixed above.
- **States:** Loading, Empty, Error, Content. No Offline banner in the sheet.
- **Screenshots 24-38:** all 15 rendered on the emulator from the real
  composables with fixture state and compared side by side: matched. Differences:
  36 shows the real reason `canceled` (the spec calls `canceled_by_user` a mock
  label); bank name reads "Monzo" rather than "Monzo Bank".
- **Deviations:** payments go through the ClearSpend backend instead of direct
  v3 calls with on-device signing (CLAUDE.md §1/§8); `FakePaymentsApi` is used
  in debug builds without a backend API key; only `SendMoneyContent`'s loading
  state has a `@Preview` (the other states are covered by the screenshot test).
- **Open issues (not fixed):**
  - After process death on Confirm, if the accounts reload fails, "Approve" does
    nothing and shows no message.
  - The 300s polling budget counts only the delays between polls, not request
    time, so wall-clock polling can exceed CLAUDE.md §8's "at most 300s".
  - Bank Selection and Transactions search use the `String` overload of
    `BasicTextField`; check cursor position after restore (Phase 7).
  - CI should also run lint.
- **Needs human:** a real sandbox payment (not attempted this session); an
  interactive walk through the sheet in the running app (this session checked
  rendered states and tests, not an end-to-end tap-through).

## Phase 6 — Analytics and Bills

Built by a dispatched general-purpose subagent, then verified in this session.

- **Build/test (reproduced):** `./gradlew clean build test` → `BUILD SUCCESSFUL
  in 2m 28s`, 1678 actionable tasks. After the nav fix below, `./gradlew build
  test` → `BUILD SUCCESSFUL in 1m 42s`. JUnit XML `tests=1308 skipped=0
  failures=0 errors=0` (1088 → 1308). Local Gradle 9.8.0 wrapper.
- **Clean checkout of `da653b8` with the committed Gradle 9.6.1 wrapper** (no
  `local.properties`): `./gradlew build test` → `BUILD SUCCESSFUL in 3m 19s`,
  1652 actionable tasks executed.
- **Instrumented (reproduced):** `AnalyticsScreensTest` `OK (16 tests)` on
  emulator-5554. Other modules' instrumented tests were not rerun.
- **Audit (reproduced):** no `kotlin.Result`/`runCatching`, `.toUi(`, `Double`
  for money (only donut geometry), `Route` in features, hand-built URLs,
  feature → feature deps, text fields, `@Ignore`/TODO, or `now()` without the
  injected clock. Only removed tests are the template placeholders.
- **States:** Analytics and Bills have Skeleton, Empty, Error, Content, Offline
  banner, an "incomplete" banner and 401 → Connect Bank.
- **Screenshots:** 17-20 compared by the orchestrator, test-fixture data:
  layout, colours and hierarchy match. Differences come from the fixtures, the
  deviations below, and direct-debit status badges (required by the brief).
- **Fix round 1:** the comparison showed the Send FAB's top cut off in the
  shared bottom nav (Phase 3 code: `shadow()` clips by default). The pill's
  shadow/background/border is now a layer behind the tabs. Checked by device
  capture before and after; no automated test covers it.
- **Also changed outside analytics:** `GetNextPaymentDateUseCase` moved to
  core:domain (month-end dates no longer drift on Home); standing-order mapper
  no longer reads fortnightly or week-in-month codes as weekly; bottom nav
  labels no longer clip at ~392dp.
- **Deviations (accepted unless the PR review says otherwise):**
  - Standing Orders tab totals its own list (spec), although screenshot 20
    shows the direct-debit total.
  - **To confirm:** Analytics and Bills cover ALL accounts, Home only the
    primary one, so "money out" can differ, and transfers between own accounts
    count in both money in and money out.
  - The tile is "Bills" (includes bill payments) with caption "N active Direct
    Debits". Only active direct debits are totalled, treated as monthly.
  - Standing-order rows have no status badge and show the reference. Unknown
    frequencies are left out of the total, with a note.
  - Switcher offers the current month and five before it. Categories are sorted
    by amount. Top merchants skips debits without `merchant_name`.
  - Current month (follows spec, may mislead): change % compares a partial
    month with a full one; "per day" divides by all days in the month.
- **Open issues (Phase 7):** with parallel reads the last one sets the offline
  flag, so the offline banner can be missed; offline, a truly empty list looks
  like a failed load; sign-out must also clear `AnalyticsRepository`'s in-memory
  snapshot.
- **Needs human:** live sandbox data (real direct-debit statuses and frequency
  codes) and a tap-through of the running app.

## Phase 7 — Polish

Built by a dispatched general-purpose subagent, then verified in this session.

- **Build/test (reproduced):** `./gradlew clean build test` (includes lint) →
  `BUILD SUCCESSFUL in 5m 14s`, 1678 actionable tasks, JUnit XML `tests=1409
  skipped=0 failures=0 errors=0` (1308 → 1409). Local Gradle 9.8.0 wrapper.
- **Clean checkout of `1639229` with the committed Gradle 9.6.1 wrapper** and the
  CI workflow's dummy values: `./gradlew build test --no-build-cache` → `BUILD
  SUCCESSFUL in 5m 49s`, 1652 actionable tasks executed.
- **Instrumented (reproduced, headless emulator):** `connectedDebugAndroidTest`
  → `BUILD SUCCESSFUL in 5m 50s`, 75 tests, 0 failures. Ran before the launcher
  icon change, which touches resources only.
- **Audit (reproduced):** no `kotlin.Result`, `.toUi(`, `Double`, `@Ignore`,
  `Route` in features, feature → feature deps, Android imports in domain, or
  removed assertions. `£` literals only in `@Preview` fixtures.
- **What was built:** Notifications (22) and Profile & Settings (23); 6-hourly
  WorkManager sync, Room-stored and system notifications, Home bell dot;
  sign-out clears tokens, Room, preferences and in-memory caches; biometric
  re-lock after 5 minutes; cache-first loading; CI runs `./gradlew build test`;
  README rewritten around the payments backend.
- **Carried-over open issues:** all six from Phases 5 and 6 fixed (Approve after
  restore, 300s polling budget, search cursor, offline banner and empty lists,
  sign-out snapshot, duplicate `/data/v1/info` client). CI now runs lint.
- **Fixed during verification:** backups disabled (`allowBackup=false` plus
  exclude rules); re-lock time was lost on API 24-27 after process death (no
  automated test for either); launcher icon was the default Android robot.
- **Deviations:** offline-first is a Room read then network refresh, not Room
  Flows; Send Money is not cache-first; balance changes raise no notification;
  Change PIN, Two-factor, Dark Mode and Support rows say "Not available yet";
  Delete Account points to Sign Out; Connected Banks opens Accounts; a threshold
  row appears when large alerts are on; sign-out also deletes saved payees;
  unused `LoadingScreen` (a spinner), `SectionHeader` and `ClearSpendTopBar`
  removed, although CLAUDE.md §9 still lists `LoadingScreen.kt`.
- **Open (not fixed):** a sync already writing during sign-out could leave a row
  behind; debug network logs include request URLs with account IDs.

## Final delivery — 38 screenshots

"Matched" means compared with the PNG by eye on emulator or test captures with
made-up data, in this or an earlier phase. No screen was checked with live bank
data.

| Screens | Verdict | Note |
|---|---|---|
| 01-06 | matched | 01-06 compared in Phase 7 |
| 07 Connecting | needs human | only the error state was seen live; loading needs a real login |
| 08 Biometric | deviation | PIN-only emulator, no name: "Welcome back" without avatar or last login |
| 09 Home | needs human | top and bottom match; the middle (safe to spend, money in/out, pending, upcoming) was not captured |
| 10-12 | matched | |
| 13-16 | matched | |
| 17-20 | matched | Phase 6 deviations apply (20 total, status badges) |
| 21 Card | matched | live capture with fixture data |
| 22-23 | matched | |
| 24-35, 37-38 | matched | rendered states from Phase 5; bank name reads "Monzo" |
| 36 | deviation | shows the real reason `canceled`, not the mock label |

## Needs you

1. Open and merge the Phase 6 PR (`feature/analytics`), then the Phase 7 PR
   (`feature/polish`, stacked on it). CI first runs when a PR is opened.
2. Register `clearspend://callback` and `clearspend://payment-result` in the
   TrueLayer Console, then log in with the Mock bank (john / doe).
3. Make one real sandbox payment through the backend.
4. On a device: scroll Home and compare it with 09, tap through Send Money, trigger a background notification,
   check biometric unlock with a fingerprint, and do a TalkBack pass.
5. A release signing key, if you want a distributable build.

## Needs human (cumulative)

- **Register `clearspend://callback` as an allowed redirect URI in the
  TrueLayer Console** — the sandbox auth page currently shows "Invalid
  redirect_uri", blocking live-data checks of every screen.
- An emulator is now attached (`emulator-5554`), so visual checks from
  Phase 4 onward use real on-device captures.

- No Android emulator/device in this environment — every phase's visual
  screenshot comparison and on-device flows (OAuth login, biometric
  prompt, real sandbox payment) are deferred to a human with a device.
- Real TrueLayer sandbox credentials: `TRUELAYER_CLIENT_SECRET` (register
  `clearspend://callback` as an allowed redirect URI in the TrueLayer
  Console too) and, later, `TRUELAYER_SIGNING_KEY` for Phase 5 payments.
- Phase 2 specifically: device login with Mock bank (john/doe) to confirm
  landing on the Dashboard placeholder; run `AuthScreensTest`
  (`connectedAndroidTest`); BiometricPrompt fingerprint + PIN-fallback
  check; process-death resume check on the Connecting screen.

## Deviations

- Branching (see Conventions above).
- `feature:payments:domain` placeholder removed outright in Phase 1 rather
  than renamed (see Conventions above).
- Phase 2 deviations: see Phase 2 section above.
