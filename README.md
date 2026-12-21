# order-service

Spring Boot service that owns **orders**. It is the **producer** in a two-service
pair; `fulfilment-service` is the consumer that calls it.

This README states what the code is *supposed* to do. It is the reference a
reviewer — human or CodeRabbit — should judge the code against. If the code and
this file disagree, one of them is a bug.

- Java 21, Spring Boot 3.3.5, Maven
- Runs on **port 8080**
- In-memory storage only; no database, no auth, no persistence across restarts

---

## What it is for

A customer creates an order with one or more lines. The service prices it,
holds it through a small lifecycle, and exposes it over HTTP so other services
can act on it.

---

## The published contract

`api/dto/OrderResponse` is the **public API shape**. Other services depend on
it over the network, with no shared library and no compile-time link.

| Field | Type | Notes |
|---|---|---|
| `id` | UUID | assigned on create |
| `customerId` | String | as supplied |
| `lines` | array | sku, quantity, unitPrice |
| `status` | String | name of the `OrderStatus` enum |
| `totalAmount` | BigDecimal | priced by the service, not the caller |
| `currency` | String | as supplied |
| `createdAt` / `updatedAt` | Instant | UTC |

**Rule:** renaming, removing, retyping or making nullable any field here is a
**breaking change**, regardless of how small the diff looks. Nothing inside this
repository will fail if you do it. The failure happens in a different repository.

---

## Business rules

**Pricing** (`pricing/PricingCalculator`)

- A line total is `quantity x unitPrice`.
- Subtotal is the sum of line totals.
- If the subtotal is **£500 or more**, a **5% bulk discount** applies.
- All money is `BigDecimal`. Rounding is **HALF_UP to 2 decimal places, applied
  once, at the end** — never per line, never with `double` or `float`.

**Order lifecycle** (`service/OrderService`)

```
PENDING ──→ CONFIRMED ──→ SHIPPED
   │             │
   └──→ CANCELLED ←┘
```

- `SHIPPED` and `CANCELLED` are terminal.
- Every transition goes through the `ALLOWED_TRANSITIONS` map. A new
  `OrderStatus` value that is not added to that map is a bug, even though it
  compiles.
- An illegal transition returns **409**, never a silent no-op.

**Validation** (`domain/`)

- `quantity` must be greater than zero.
- `unitPrice` must not be negative.
- An order must have at least one line.
- These invariants are enforced in the records' compact constructors, so an
  invalid object cannot exist. Moving validation out to the controller would
  weaken that.

---

## Endpoints

| Method | Path | Does |
|---|---|---|
| `POST` | `/api/orders` | Create. Returns **201** + `Location` |
| `GET` | `/api/orders/{id}` | Fetch one. **404** if unknown |
| `GET` | `/api/orders?customerId=` | List, optionally filtered |
| `PATCH` | `/api/orders/{id}/status` | Transition. **409** if not allowed |
| `DELETE` | `/api/orders/{id}` | Cancel. **204** |
| `POST` | `/api/exports` | Write orders to CSV for finance. **201** + file name |
| `GET` | `/api/exports/download?file=` | Download a finished export. **404** if unknown |
| `POST` | `/api/reconciliation` | Match a camt.053 bank statement against orders |

**Errors** are RFC 7807 `ProblemDetail`, via `GlobalExceptionHandler`:

| Condition | Status |
|---|---|
| Order not found | 404 |
| Illegal status transition | 409 |
| Export file not found | 404 |
| Missing or wrong finance API key | 401 |
| Bank statement is not valid XML | 400 |
| Bad request body | 400, listing every field error at once |

---

## Running it

```bash
export JAVA_HOME="$HOME/.local/tools/jdk-21.0.13.1+2/Contents/Home"
export PATH="$JAVA_HOME/bin:$HOME/.local/tools/apache-maven-3.9.9/bin:$PATH"
mvn spring-boot:run
```

Tests: `mvn test` — covers pricing, the lifecycle rules and the finance export.

---

## Finance exports

`POST /api/exports` writes the matching orders to a CSV in `orders.exports.dir`
and returns its file name. finance-reporting passes a `callbackUrl` so it is told
when the file is ready, then downloads it from `GET /api/exports/download`.

```json
{
  "customerId": "CUST-1",
  "fileNameTemplate": "orders-${date:yyyy-MM-dd}",
  "compress": true,
  "callbackUrl": "https://finance-reporting.internal/hooks/exports"
}
```

The callback is signed with HMAC-SHA256 in the `X-Export-Signature` header.

## Payment reconciliation

Finance upload the day's ISO 20022 camt.053 bank statement to
`POST /api/reconciliation` (`Content-Type: application/xml`). Customers are asked
to use their order id as the payment reference. Each credit entry is matched on
that reference, and the report lists:

- `matched`: orders paid in full, in the right currency
- `mismatched`: orders paid the wrong amount or currency
- `unmatchedReferences`: payments we could not tie to an order

It is read-only for now: nothing changes an order's status yet.

## Finance API key

`/api/exports` and `/api/reconciliation` expose every customer's orders and
payments, so they require the `X-Finance-Api-Key` header. Set `FINANCE_API_KEY`
in each environment. The order endpoints stay open.

---

## Known, deliberate limitations

These are **choices, not oversights**. A review that flags them is not wrong,
but they are out of scope for a demo repository:

- `OrderRepository` is an in-memory `ConcurrentHashMap`. No database.
- No authentication on the order endpoints, and no authorisation, rate limiting
  or audit log. The finance endpoints use a shared API key.
- No idempotency key on create.
- No pagination on the list endpoint.
- Currency is only pattern-checked as three uppercase letters; it is not
  validated against the real ISO-4217 list, so `ZZZ` is accepted.
- Discount thresholds are constants, not configuration.

---

## Why this repository exists

It is one half of a demo about **cross-repository review**. The other half is
`fulfilment-service`, which maintains its own hand-written copy of
`OrderResponse`. A one-line, perfectly reasonable rename in this repository
breaks that service at runtime, with a green build and a green test suite on
both sides. See `DEMO.md` alongside these repositories for the run-sheet.
