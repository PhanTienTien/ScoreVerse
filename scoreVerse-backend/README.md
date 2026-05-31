# scoreverse-backend

Spring Boot API (Java 21) — Phase A: Flyway schema + JPA core entities.

## Prerequisites

- JDK 21
- Maven 3.9+
- Docker (for PostgreSQL local & integration tests)

## Local database

```bash
docker compose up -d
```

Defaults match `application.yml`: `scoreverse` / `scoreverse` @ `localhost:5432/scoreverse`.

## Run API

```bash
mvn spring-boot:run
```

Flyway applies migrations on startup (`V1`–`V5`). Hibernate `ddl-auto=validate`.

Health: http://localhost:8080/actuator/health

## Migrations

| Version | File | Scope |
|---------|------|--------|
| V1 | `V1__create_identity_tables.sql` | users, refresh_tokens |
| V2 | `V2__create_catalog_tables.sql` | products, variants, tags, bundle, media |
| V3 | `V3__create_commerce_tables.sql` | cart, orders, payments |
| V4 | `V4__create_subscription_and_wishlist_tables.sql` | plans, subscriptions, entitlements, wishlist |
| V5 | `V5__create_cms_and_media_jobs_tables.sql` | cms_pages, media_processing_jobs |

Design reference: [`../docs/ERD-DESIGN.md`](../docs/ERD-DESIGN.md), [`../docs/CORE-IMPLEMENTATION-PHASE.md`](../docs/CORE-IMPLEMENTATION-PHASE.md).

## Tests

```bash
mvn test
```

`SchemaValidationTest` uses Testcontainers PostgreSQL (skipped if Docker unavailable).

## Phase B — Auth (implemented)

| Method | Path | Auth |
|--------|------|------|
| POST | `/api/v1/auth/register` | Public |
| POST | `/api/v1/auth/login` | Public |
| POST | `/api/v1/auth/refresh` | Public (body: `refreshToken`) |
| POST | `/api/v1/auth/logout` | Bearer + optional `refreshToken` in body |
| GET | `/api/v1/me` | Bearer |

- Access JWT (HS256): claims `sub`, `role` — TTL default **900s** (`JWT_ACCESS_TTL_SECONDS`).
- Refresh: opaque token, **SHA-256 hash** in DB, rotation on refresh.
- Env: `JWT_SECRET` (min 32 chars), `JWT_ACCESS_TTL_SECONDS`, `JWT_REFRESH_TTL_DAYS`, `CORS_ALLOWED_ORIGINS`.

### Example

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"you@example.com","password":"password123"}'
```

## Phase C — Catalog (implemented)

| Method | Path | Auth |
|--------|------|------|
| GET | `/api/v1/products` | Public — filters: `q`, `instrument`, `genre`, `difficulty`, `key`, `tag`, `page`, `size` |
| GET | `/api/v1/products/{slug}` | Public |
| GET | `/api/v1/products/{slug}/variants/{sku}` | Public |
| GET | `/api/v1/admin/products/{id}` | Admin |
| POST | `/api/v1/admin/products` | Admin |
| PATCH | `/api/v1/admin/products/{id}` | Admin |
| POST | `/api/v1/admin/products/{id}/variants` | Admin |
| PATCH | `/api/v1/admin/variants/{id}` | Admin |
| POST | `/api/v1/admin/variants/{id}/media` | Admin — metadata only (no file) |
| POST | `/api/v1/admin/products/{id}/publish` | Admin |
| POST | `/api/v1/admin/products/{id}/unpublish` | Admin |

Search `q` uses PostgreSQL `tsvector` on title + description.

### Tạo admin dev (SQL hoặc insert user `role=ADMIN`)

Đăng nhập admin rồi gọi các endpoint `/api/v1/admin/**`.

## Phase D — Media (implemented)

| Method | Path | Auth |
|--------|------|------|
| POST | `/api/v1/admin/variants/{id}/media/upload` | Admin — multipart `file` + `mediaType` |
| GET | `/api/v1/media/{assetId}/preview` | Public (preview asset types, published product) |
| GET | `/api/v1/media/{assetId}/stream` | Bearer — full audio (`AUDIO_FULL`) |
| GET | `/api/v1/media/{assetId}/download` | Bearer — full PDF (`PDF_ORIGINAL` + entitlement) |

- Storage: local filesystem (`scoreverse.media.storage-root`, default `./data/media`).
- PDF upload → `@Async` job → PDFBox render + watermark/blur page 2+ → `PDF_PREVIEW_PAGE` assets.
- `AccessDecisionService`: Pro subscription (active period), `FULL_AUDIO_PRODUCT`, `FULL_PDF`, admin bypass.
- Env: `MEDIA_STORAGE_ROOT`, `MEDIA_PUBLIC_BASE_URL`.

### Example upload (admin)

```bash
curl -s -X POST "http://localhost:8080/api/v1/admin/variants/{variantId}/media/upload" \
  -H "Authorization: Bearer $TOKEN" \
  -F "mediaType=PDF_ORIGINAL" \
  -F "file=@score.pdf"
```

## Phase E — Commerce + VNPay (implemented)

| Method | Path | Auth |
|--------|------|------|
| GET | `/api/v1/cart` | Bearer |
| POST | `/api/v1/cart/items` | Bearer — `{ "variantId", "quantity" }` |
| PATCH | `/api/v1/cart/items/{lineId}` | Bearer |
| DELETE | `/api/v1/cart/items/{lineId}` | Bearer |
| POST | `/api/v1/checkout` | Bearer — `{ orderId, paymentId, vnpayPaymentUrl }` |
| GET | `/api/v1/orders` | Bearer |
| GET | `/api/v1/orders/{id}` | Bearer |
| POST | `/api/v1/admin/orders/{id}/refund` | Admin |
| GET | `/api/v1/payments/vnpay/return` | Public — redirect về frontend |
| POST | `/api/v1/payments/vnpay/ipn` | Public — VNPay IPN (idempotent) |

Sau IPN thành công: cấp entitlement theo loại sản phẩm; xóa giỏ hàng.

**VNPay sandbox** (đăng ký tại [sandbox.vnpayment.vn](https://sandbox.vnpayment.vn)):

```bash
# .env hoặc biến môi trường trước khi chạy app
set VNPAY_TMN_CODE=your-tmn-code
set VNPAY_HASH_SECRET=your-hash-secret
set VNPAY_RETURN_URL=http://localhost:8080/api/v1/payments/vnpay/return
set VNPAY_FRONTEND_RETURN_BASE=http://localhost:3000/checkout/result
```

Cấu hình **IPN URL** trên cổng VNPay merchant trỏ tới `http://<host-public>/api/v1/payments/vnpay/ipn` (local dev cần ngrok nếu test IPN thật từ VNPay).

## Next step (Phase F)

Subscription Pro + entitlement cache — see [`../docs/CORE-IMPLEMENTATION-PHASE.md`](../docs/CORE-IMPLEMENTATION-PHASE.md).
