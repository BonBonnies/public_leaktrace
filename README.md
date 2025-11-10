# LeakTrace

Spring Boot 3 / Java 21 service for vendor data attribution.

## Why this exists

We send customer data to external vendors (example: `support-analytics-prod`).  
If that data leaks later, it's hard to prove which vendor leaked it.

LeakTrace solves that by:
- tagging every outbound payload with a signed vendor watermark
- keeping an audit trail of what we sent
- letting us verify leaked JSON later

This is about accountability and evidence.

## How it works

### 1. Watermark on the way out
When we send JSON to a vendor, we attach an `_lt` object to the payload. `_lt` contains:
- `rid`: vendor id (who this copy was for)
- `ts`: timestamp
- `digest`: sha256 of the payload we actually sent
- `sig`: Ed25519 signature over those claims

If the vendor changes anything and leaks it, the signature won't match.

This happens in `POST /api/v1/forward`.

### 2. Audit trail
Every send is logged to an append-only file on disk:
- timestamp
- vendor id
- digest
- HTTP status
- requestId

We do not log raw PII in the audit file. Only metadata + hash.

You can query recent sends for a vendor with:
`GET /api/v1/audit/search?partner=support-analytics-prod`
(Requires header `X-Admin-Key: dev-admin-key`.)

### 3. Leak verification
If some JSON shows up (Slack paste, ticket, etc), we can send that blob to:
`POST /api/v1/verify`

The response tells you:
- was it watermarked
- which vendor it was issued to
- if the signature is valid
- the public key so it can be proven externally

This is what you hand to security / legal.

## UI

The dashboard (`index.html`) is just a thin client for the APIs.

It has two parts:

### "Run Trace Check"
Calls `POST /api/v1/simulate/leak-flow`.

That does:
1. Build a mock customer record (example: Jan Kowalski, region=PL, tier=gold)
2. Send it to `support-analytics-prod` through the real `/forward` endpoint
3. Capture exactly what the vendor "received"
4. Run `/verify` on that captured payload

The UI shows:
- the payload with `_lt`
- whether verification passed
- which vendor was identified
- a requestId

This demonstrates end-to-end attribution in one click.

### "Recent Sends"
Calls `GET /api/v1/audit/search?partner=support-analytics-prod`
(with `X-Admin-Key: dev-admin-key`).

Shows the most recent deliveries to that vendor:
- timestamp
- status
- requestId
- digest

This is effectively the audit trail.

## Endpoints (summary)

- `POST /api/v1/forward`  
  Add watermark for a vendor, forward the payload, write audit receipt.

- `POST /api/v1/verify`  
  Given some JSON, tell me who it was issued to and whether the signature is valid.

- `GET /api/v1/audit/search?partner=support-analytics-prod`  
  Return recent sends for that vendor from the append-only log. Admin key required.

- `POST /api/v1/simulate/leak-flow`  
  Used by the dashboard. Runs generate → forward → capture → verify so you don’t have to do it manually.

## Storage / keys

- Signing keys (Ed25519) are generated on first run and stored under:
  `~/.leaktrace/keys/`

- The audit log is stored at:
  `~/.leaktrace/receipts.jsonl`

Both are local files so the project can run without a database.

---
This is not prevention. This is proof.