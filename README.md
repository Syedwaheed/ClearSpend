# ClearSpend

UK personal-finance Android app (Kotlin, Jetpack Compose, Material 3) built on the
TrueLayer **sandbox**. Architecture and conventions: see `CLAUDE.md`.

## Requirements

- JDK 17
- Android SDK 37 (`minSdk` 24)

## Setup

Add these keys to `local.properties` (git-ignored, never commit it):

```
sdk.dir=/path/to/android/sdk

# Bank data (TrueLayer Data API)
TRUELAYER_CLIENT_ID=sandbox-your-client-id
TRUELAYER_CLIENT_SECRET=your_sandbox_secret
TRUELAYER_REDIRECT_URI=clearspend://callback
TRUELAYER_SANDBOX=true

# Payments (ClearSpend backend)
BACKEND_API_KEY=the_APP_API_KEY_set_on_the_backend
BACKEND_BASE_URL=https://clearspend-backend.onrender.com   # optional, this is the default
```

The `build-logic` convention plugins expose them as `BuildConfig` fields. A missing key
becomes an empty string, so the project still builds:

- without a TrueLayer secret, connecting a bank fails with "Couldn't connect your bank";
- without `BACKEND_API_KEY`, a **debug** build uses a fake payments stack (with chips to
  simulate each failure screen).

In the TrueLayer Console, allow both redirect URIs: `clearspend://callback` (bank
connection) and `clearspend://payment-result` (return from authorising a payment).

## Sandbox login

Pick any bank (the Mock bank `uk-cs-mock` is always offered), then sign in with
`john` / `doe`.

## How payments work

The app does not call TrueLayer's Payments API and holds no signing key. It calls the
ClearSpend payments backend (`android-integration.md`), which holds the TrueLayer
credentials and signs the requests. The app then hands the returned `resource_token`
to the TrueLayer Android SDK for authorisation and polls the backend for the status.

## Security notes

This is a sandbox portfolio app. Before any production use:

- **`client_secret` is still in the APK** for the Data API token exchange and refresh.
  Anything in an APK can be extracted, so both must move to a backend. The calls sit
  behind `AuthApi` (`feature:auth:data`).
- **The request signing key must live only on a backend.** That is already the case for
  payments; keep it that way.
- **`BACKEND_API_KEY` is only a basic gate**, for the same reason as above. The backend
  needs real per-user authentication.

Tokens are encrypted at rest with Tink. Signing out (Profile & Settings) deletes the
tokens, the Room database, preferences and in-memory caches.

## Background alerts

A WorkManager job runs about every 6 hours (and once when the app opens) to look for
large debits, money received, bills due tomorrow and the outcome of payments made in the
app. Android may delay it. Allow notifications to see them outside the app.

## Build

```bash
./gradlew build                      # compile, lint, unit tests
./gradlew test                       # unit tests
./gradlew connectedDebugAndroidTest  # instrumented tests (device or emulator)
```

CI (`.github/workflows/ci.yml`) runs `./gradlew build test` on pull requests with
dummy credentials.
