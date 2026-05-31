# ScoreVerse — Core Infrastructure & Core Domain Implementation

Giai đoạn **sau khi Foundation Setup đã xong** (project Spring Boot / Next.js, Docker, env, Flyway cấu hình, convention, CI skeleton). Đây là lúc **bắt đầu code thật**, nhưng vẫn theo **thứ tự kiến trúc** và **vertical slices** — không lao vào feature ngẫu nhiên.

**Điều kiện vào giai đoạn này:** hoàn thành checklist Foundation trong [`IMPLEMENTATION-DELIVERY-PHASE.md`](./IMPLEMENTATION-DELIVERY-PHASE.md) §3–4.

**Tham chiếu thiết kế:** [`ERD-DESIGN.md`](./ERD-DESIGN.md), [`DOMAIN-MODEL.md`](./DOMAIN-MODEL.md), [`API-CONTRACT.md`](./API-CONTRACT.md), [`MODULE-DESIGN.md`](./MODULE-DESIGN.md), [`SEQUENCE-FLOWS.md`](./SEQUENCE-FLOWS.md), [`PERMISSION-MATRIX.md`](./PERMISSION-MATRIX.md), [`STATE-MACHINES.md`](./STATE-MACHINES.md), [`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md).

---

## 1. Vị trí trong lifecycle

```text
Foundation Setup                    ← đã xong
    ↓
Core Infrastructure & Core Domain   ← BẠN Ở ĐÂY
    ↓
Integration (end-to-end)
    ↓
Testing → Deployment → Observability
```

### Flow chuẩn sau Foundation

```text
Foundation
    ↓
Core Infrastructure (DB migration, entities, wiring)
    ↓
Identity & Security
    ↓
Core Domain (Catalog)
    ↓
Media Pipeline
    ↓
Commerce
    ↓
Subscription + Authorization layer
    ↓
Frontend integration (theo slice)
    ↓
Integration
```

---

## 2. Nguyên tắc thực thi

| Nguyên tắc | Ý nghĩa |
|------------|---------|
| **Vertical slices** | Mỗi phase hoàn thành một luồng end-to-end (API + DB + test tối thiểu), không “nửa controller” rải rác. |
| **Consistency > tốc độ** | Giữ boundary module, naming, response format — [`CODING-CONVENTIONS.md`](./CODING-CONVENTIONS.md). |
| **Catalog trước** | Product / variant / media là trái tim; commerce & subscription phụ thuộc catalog. |
| **Không random feature** | Không code theo hứng; bám Phase A→G bên dưới. |

---

## 3. Phase A — DB migrations + core entities

**Việc đầu tiên sau Foundation:** Flyway migration + JPA entity (hoặc schema-first tương đương).

### Migration gợi ý

```text
db/migration/
  V1__init_core_tables.sql      # users, refresh_tokens
  V2__catalog_tables.sql        # products, variants, tags, media_assets
  V3__commerce_tables.sql       # cart, orders, payments (khi tới Phase E)
  V4__subscription_entitlement.sql
```

*(Tách file theo bounded context — có thể gộp V1+V2 nếu team nhỏ, nhưng **không** tạo bảng tay trên DB.)*

### Entity ưu tiên cực cao (Phase A)

| Entity | Ghi chú |
|--------|---------|
| `users` | `role` enum `ADMIN` \| `CUSTOMER` trên user ([`ERD-DESIGN.md`](./ERD-DESIGN.md) — không bảng `roles` riêng trừ khi đổi thiết kế) |
| `refresh_tokens` | Hash token, revoke |
| `products` | Slug, type, status, visibility |
| `product_variants` | Giá, sku, instrument/genre/difficulty/key |
| `tags` / `product_tags` | Search/filter MVP |
| `media_assets` | storage_key, media_type, processing_status |

**Vì sao catalog trước:** media, commerce, search, entitlement đều cần định danh product/variant.

### Deliverable Phase A

- [x] Migration V1–V5 trong `scoreverse-backend` (Flyway)
- [x] JPA entities + repositories cơ bản
- [x] `SchemaValidationTest` (Testcontainers)
- [ ] Chạy `docker compose up` + `mvn spring-boot:run` trên máy dev (xác nhận local)

---

## 4. Phase B — Identity & Security

**Identity foundation** — build thật filter chain, không mock lâu dài.

### Backend

- JWT access (~15 phút), refresh (hash DB)
- Spring Security: public vs authenticated vs `/admin/**`
- RBAC: `ADMIN`, `CUSTOMER` — Pro **không** là role ([`MVP-SPEC.md`](./MVP-SPEC.md) §7)

### Endpoints đầu tiên ([`API-CONTRACT.md`](./API-CONTRACT.md))

```text
POST /api/v1/auth/register    # nếu MVP có self-register — chốt product
POST /api/v1/auth/login
POST /api/v1/auth/refresh
POST /api/v1/auth/logout
GET  /api/v1/me
```

### Deliverable Phase B (Slice 1: Auth end-to-end)

- [x] Register / login → access + refresh (`scoreverse-backend`)
- [x] Refresh rotation + logout revoke
- [x] `GET /api/v1/me` với Bearer
- [x] JWT filter + Spring Security + CORS
- [x] `AuthIntegrationTest`, `AuthServiceTest`
- [ ] Frontend: trang login + API client (repo `scoreverse-frontend` — chưa scaffold)

---

## 5. Phase C — Catalog module

**Feature domain đầu tiên** sau auth.

### Domain / persistence

- `Product`, `ProductVariant`, `MediaAsset` (metadata), `Tag`
- Publish/unpublish, DRAFT → PUBLISHED ([`STATE-MACHINES.md`](./STATE-MACHINES.md))
- **Category:** MVP dùng **tags + filter fields** trên variant; không bắt buộc bảng `categories` trừ khi đổi ERD

### APIs

```text
GET  /api/v1/products              # public list + filter
GET  /api/v1/products/{slug}     # detail + variants
POST /api/v1/admin/products
PATCH /api/v1/admin/products/{id}
POST /api/v1/admin/products/{id}/variants
...
```

### Deliverable Phase C (Slice 2: Catalog end-to-end)

- [x] Admin tạo product + variant + media metadata (`scoreverse-backend`)
- [x] Publish / unpublish
- [x] Public list/detail theo slug + variant by SKU
- [x] Search/filter: instrument, genre, difficulty, key, tags + FTS (`q`)
- [x] `CatalogIntegrationTest`, `SlugGeneratorTest`
- [ ] Frontend: catalog list + product detail (repo `scoreverse-frontend`)

---

## 6. Phase D — Media infrastructure & pipeline

Module **khó** đầu tiên — bám [`MODULE-DESIGN.md`](./MODULE-DESIGN.md) `media`.

### Build

- Upload service (presigned hoặc multipart)
- Storage abstraction (S3-compatible)
- Signed access cho object private
- Preview pipeline (async)
- Endpoint stream (skeleton entitlement — có thể deny tất cả trước Phase F)

### PDF preview pipeline

```text
Upload PDF
    → Save original (private)
    → Enqueue job (Spring @Async)
    → PDFBox + ImageIO: render pages
    → Watermark tĩnh "PREVIEW ONLY" / blur trang 2+
    → Lưu preview assets (CDN/public)
    → media_assets.processing_status = READY
```

### Audio preview

- Cấu hình `preview_config` trên asset (đoạn / duration theo bài)

### Audio streaming (bước đầu trong Phase D)

```text
GET /api/v1/media/{assetId}/stream
```

```text
JWT validation
    → Entitlement check (stub → full ở Phase F)
    → Range request MP3 response
```

### APIs (implemented in `scoreverse-backend`)

```text
POST /api/v1/admin/variants/{variantId}/media/upload   # multipart: file + mediaType
GET  /api/v1/media/{assetId}/preview                   # public (preview types)
GET  /api/v1/media/{assetId}/stream                    # JWT + entitlement / Pro
GET  /api/v1/media/{assetId}/download                  # JWT + FULL_PDF entitlement
```

Config: `scoreverse.media.storage-root` (local filesystem MVP), `MEDIA_STORAGE_ROOT` env.

### Deliverable Phase D (Slice 3: Media preview end-to-end)

- [x] Admin upload PDF → async PDFBox preview pages (`PDF_PREVIEW_PAGE`)
- [x] Guest/customer audio preview (`AUDIO_PREVIEW`) — public `GET .../preview`
- [x] Stream endpoint: JWT + `AccessDecisionService` (Pro subscription / owned variant / admin) + HTTP Range
- [x] Download full PDF: entitlement `FULL_PDF` on variant (admin bypass)
- [x] Tests: `PdfPreviewProcessorTest`, `MediaIntegrationTest` (Testcontainers)
- [ ] Frontend: preview player / PDF viewer (repo `scoreverse-frontend`)

---

## 7. Phase E — Commerce + VNPay

### Build

- Cart (per user)
- Checkout → `Order` PENDING + `Payment` PENDING + URL VNPay
- IPN / return handler — **idempotent** ([`SEQUENCE-FLOWS.md`](./SEQUENCE-FLOWS.md))

### Webhook flow (đúng thứ tự nghiệp vụ)

```text
VNPay IPN / return
    → Verify signature + amount + txn ref
    → Update Payment SUCCESS, Order PAID (nếu chưa xử lý)
    → Grant entitlement theo order lines
    → Unlock PDF/audio owned
```

*(Order được **tạo lúc checkout**, không tạo lúc webhook.)*

### APIs (implemented in `scoreverse-backend`)

```text
GET    /api/v1/cart
POST   /api/v1/cart/items
PATCH  /api/v1/cart/items/{lineId}
DELETE /api/v1/cart/items/{lineId}
POST   /api/v1/checkout
GET    /api/v1/orders
GET    /api/v1/orders/{id}
POST   /api/v1/admin/orders/{id}/refund
GET    /api/v1/payments/vnpay/return
POST   /api/v1/payments/vnpay/ipn
```

Env VNPay: `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, `VNPAY_RETURN_URL`, `VNPAY_FRONTEND_RETURN_BASE`.

### Deliverable Phase E (Slice 4: Commerce end-to-end)

- [x] Add cart → checkout → redirect VNPay sandbox URL
- [x] IPN idempotent → `Payment` SUCCESS, `Order` PAID, grant entitlement (`FULL_PDF` / `FULL_AUDIO_PRODUCT`, bundle expand)
- [x] Customer `GET /orders`, `GET /orders/{id}`
- [x] Admin refund → `Order` REFUNDED + revoke entitlements theo `source_id`
- [x] Tests: `VnPaySignatureServiceTest`, `CommerceIntegrationTest` (Testcontainers)
- [ ] Frontend: cart + checkout redirect + order history

---

## 8. Phase F — Subscription + entitlement + authorization layer

### Build

- `subscription_plans`, `subscriptions`
- `entitlements` (permission + resource_scope)
- Pro checkout VNPay (kỳ đầu)
- Redis cache subscription snapshot ([`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md))

### Flow Pro

```text
User buys Pro
    → Payment success
    → Subscription ACTIVE (current_period_*)
    → Grant FULL_AUDIO_CATALOG (entitlement)
    → Stream catalog allowed
```

### Policy engine lite

Unify trong **`AccessDecisionService`** (hoặc tên tương đương):

- Purchase access (owned PDF / audio variant)
- Subscription access (catalog stream)
- Media protection (preview vs full)
- Không tin subscription từ JWT ([`PERMISSION-MATRIX.md`](./PERMISSION-MATRIX.md))

### Deliverable Phase F

- [ ] Subscribe Pro monthly/yearly (sandbox)
- [ ] Cancel at period end — vẫn stream đến hết kỳ
- [ ] Stream full audio khi Pro hoặc owned
- [ ] Download PDF chỉ khi entitlement `FULL_PDF_*`
- [ ] Unit test entitlement matrix chính

---

## 9. Phase G — CMS + polish

- CMS lite: about, blog, landing ([`API-CONTRACT.md`](./API-CONTRACT.md) `/cms/**`)
- Wishlist (nếu chưa làm trong Phase C/E)
- Admin polish, error UX, rate limit stream/login

---

## 10. Frontend integration (song song theo slice)

Không đợi hết backend mới làm FE — **mỗi slice backend xong thì nối FE tương ứng**.

| Page / flow | Ưu tiên | Phase gắn |
|-------------|---------|-----------|
| Login / register | Cao | B |
| Catalog list | Cực cao | C |
| Product detail + preview | Cực cao | C, D |
| Audio preview player | Cực cao | D |
| Cart / checkout | Cao | E |
| Library / purchases | Cao | E |
| Pro subscription UI | Cao | F |
| CMS pages | Vừa | G |

---

## 11. Thứ tự tóm tắt (checklist)

```text
Phase A:  DB migrations + core entities
Phase B:  Auth & Security          (Slice 1)
Phase C:  Catalog                (Slice 2)
Phase D:  Media pipeline + stream (Slice 3)
Phase E:  Commerce + VNPay       (Slice 4)
Phase F:  Subscription + entitlement + access layer
Phase G:  CMS + polish
```

Sau các phase trên → **Integration** (full customer journey, admin upload → sell → Pro) theo [`IMPLEMENTATION-DELIVERY-PHASE.md`](./IMPLEMENTATION-DELIVERY-PHASE.md) §6–9.

---

## 12. Chuyển giai đoạn tư duy

Từ **software architecture** (docs) sang **software delivery** (code có boundary).

Lúc này **consistency**, **sequencing**, **module boundaries** quan trọng hơn **code nhanh**.

---

## 13. Liên kết tài liệu

| Tài liệu | Vai trò |
|----------|---------|
| [`IMPLEMENTATION-DELIVERY-PHASE.md`](./IMPLEMENTATION-DELIVERY-PHASE.md) | Foundation + delivery tổng |
| **File này** | Sau Foundation → core code theo phase A–G |
| [`IMPLEMENTATION-DESIGN-ROADMAP.md`](./IMPLEMENTATION-DESIGN-ROADMAP.md) | Design trước khi vào delivery |

---

*Bản nháp v1 — 2026-05-19.*
