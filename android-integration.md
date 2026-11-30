# ClearSpend backend: Android integration guide

Context for whoever (human or Claude Code) is working on the Android app. The backend lives in a
separate repo (`clearspend-backend`, Ktor/Kotlin) and is already deployed and tested. Your job is the
app side only: call this backend, then hand the user to their bank to approve the payment.

## What exists

- Backend base URL: `https://clearspend-backend.onrender.com`
- It wraps **TrueLayer Payments API v3 (SANDBOX only for now)**. No real money moves.
- The app never talks to TrueLayer's API directly and never holds TrueLayer secrets. It only calls this backend.
- Webhooks from TrueLayer land on the backend (`POST /webhooks/truelayer`). The app never calls that route.
- Verified end to end with curl: create payment -> approve on mock bank -> status `settled`, plus webhooks received.

## Auth

Every `/payments` call needs this header:

```
X-API-Key: <shared secret>
```

The key is the `APP_API_KEY` set on the Render service. Ask the owner for it. **Never commit it.** Read it
from `local.properties` / `BuildConfig` (e.g. `buildConfigField`) and keep it out of git. Note: a key shipped
inside an APK can be extracted, so treat it as a basic gate, not strong security. Real user auth is a later step.

Missing or wrong key -> `401 {"error":"Unauthorized"}`.

## Endpoints

### `GET /health`
No auth. Returns `ok`. The service is on a sleeping tier, so the first call after idle can take ~50s. Use a
generous timeout (60s) on the first request, or ping `/health` when the app opens.

### `POST /payments`  (create a payment)

Headers: `X-API-Key`, `Content-Type: application/json`, and optionally `Idempotency-Key`.

**`Idempotency-Key` (optional, recommended):** 1-64 characters from `A-Z a-z 0-9 _ -` (a UUID is ideal). Generate ONE
key per payment attempt and reuse it for any retry of that same attempt (timeout, dropped connection). The
retry must send the identical body. TrueLayer then returns the original payment instead of creating a duplicate.
Use a NEW key for a genuinely new payment. Invalid key -> `400 {"error":"Invalid Idempotency-Key"}`. If omitted,
the backend makes its own, which gives no retry protection.

Request body:
```json
{
  "amount_in_minor": 1000,
  "currency": "GBP",
  "reference": "test-001",
  "user": { "name": "Test User", "email": "test@example.com" }
}
```
- `amount_in_minor`: integer, smallest currency unit (1000 = 10.00 GBP). Must be >= 1.
- `currency`: 3-letter code, e.g. `GBP`.
- `reference`: non-blank string shown on the bank statement.
- `beneficiary` (OPTIONAL): the payee to pay, so the app's Payee step can be real:
  ```json
  "beneficiary": { "account_holder_name": "Jane Doe", "sort_code": "12-34-56", "account_number": "12345678" }
  ```
  `sort_code` may contain dashes/spaces (6 digits after cleaning), `account_number` is 8 digits, name 1-140 chars.
  UK sort-code/account-number accounts only. If `beneficiary` is omitted the money goes to the backend's own
  merchant account. Bad values give `400` with `{"error":"Invalid payee name" | "Invalid sort code" | "Invalid account number"}`.
  The backend chooses `reference` handling and return URI; the app never sends those to TrueLayer.
- `user.name` is **required by TrueLayer**, plus **either** `user.email` **or** `user.phone`. Missing these
  gives a `502`. `user.id` is optional (send it back to reuse a TrueLayer user).

Success `201`:
```json
{
  "id": "1f1f2b74-...",
  "resource_token": "eyJ...",
  "status": "authorization_required",
  "user_id": "2ad81134-...",
  "hosted_page_url": null
}
```
`hosted_page_url` is always `null`. TrueLayer does not return it, so **the app builds the payment page link
itself** (see "Sending the user to their bank").

Errors: `400 {"error":"Invalid request body"}` (bad JSON or missing fields),
`400 {"error":"Invalid amount, currency or reference"}`, the payee `400`s above, `401`, `502 {"error":"Could not create payment"}`.

### `GET /payments/{id}`  (payment status)

Header: `X-API-Key`. Success `200`:
```json
{ "id": "...", "status": "settled", "failure_stage": null, "failure_reason": null }
```
`status` values: `authorization_required`, `authorizing`, `authorized`, `executed`, `settled`, `failed`.
- `executed` = the bank accepted and sent the payment. `settled` = money arrived in the backend's own merchant
  account. `failed` = see `failure_stage` and `failure_reason`.
- **`executed` is the FINAL success status for payments with a `beneficiary`** (money goes straight to the
  payee's bank, so TrueLayer never sends `settled`). `settled` only occurs when no `beneficiary` was sent.
  Verified: a payee payment ends at `executed` and never reaches `settled`. **Never wait for `settled` or the
  app will think payee payments never complete.**
- Treat `executed` and `settled` as success, `failed` as failure, everything else as "still in progress".
- Errors: `404 {"error":"Payment not found"}`, `502 {"error":"Could not fetch payment"}`, `401`.

## App flow to implement

1. User enters amount and payer details -> `POST /payments` -> keep `id` and `resource_token`.
2. Send the user to their bank (below).
3. After the bank step (polling may start at create time and run up to ~300s total, since the user can spend minutes at the bank), **poll** `GET /payments/{id}` every ~2s (stop after ~60s, or at
   `settled` / `executed` / `failed`). Show the matching UI. Do not trust the deep link alone for success.
4. The backend updates status from TrueLayer webhooks, so polling normally sees the final state quickly.

## Sending the user to their bank

Two options:

**A. TrueLayer Payments Android SDK (preferred for a native app).** Initialise it for the SANDBOX
environment, then start the payment with `id` + `resource_token` and the return URI below. Look up the
current SDK artifact and API in TrueLayer's docs ("TrueLayer Payments SDK Android") rather than guessing it.

**B. Browser fallback.** Open (Custom Tab) this URL, built from the create response:
```
https://payment.truelayer-sandbox.com/payments#payment_id=<id>&resource_token=<resource_token>&return_uri=<return_uri>
```
Use the registered return URI below. In the sandbox, pick the mock bank (Mock Payments UK) and approve.

## Return URI / deep link

The backend is configured with `TRUELAYER_RETURN_URI=clearspend://payment-result`, and that URI is registered
in the TrueLayer Console. The app must declare an intent filter for it:
```xml
<intent-filter>
  <action android:name="android.intent.action.VIEW" />
  <category android:name="android.intent.category.DEFAULT" />
  <category android:name="android.intent.category.BROWSABLE" />
  <data android:scheme="clearspend" android:host="payment-result" />
</intent-filter>
```
Also registered: `clearspend://callback`. Do not invent other schemes. Any new return URI must be added in the
TrueLayer Console (Settings -> Redirect URIs) and in the backend env var.

## Things to know

- Sandbox only. Going live means backend changes (base URLs, credentials), not app changes, apart from the SDK environment.
- Payment status is stored in memory on the backend and resets when it redeploys. After a redeploy the
  backend falls back to asking TrueLayer, so statuses are still correct, just a little slower.
- Never put TrueLayer client secrets, signing keys or the backend API key in the app repo.
- Use HTTPS only. Set sensible timeouts (connect 15s, read 60s for the first call after idle).

## Quick curl for debugging the backend

```bash
export BASE=https://clearspend-backend.onrender.com
export KEY='<APP_API_KEY>'   # no trailing newline!
curl -s -X POST "$BASE/payments" -H "X-API-Key: $KEY" -H "Content-Type: application/json" \
  -d '{"amount_in_minor":1000,"currency":"GBP","reference":"test-001","user":{"name":"Test User","email":"test@example.com"}}'
curl -s "$BASE/payments/<id>" -H "X-API-Key: $KEY"
```
