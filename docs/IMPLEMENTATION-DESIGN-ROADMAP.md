# ScoreVerse — Implementation Design Roadmap

Tài liệu này bổ sung [`MVP-SPEC.md`](./MVP-SPEC.md): **đã có requirement & kiến trúc tổng thể**, bước tiếp theo là **Implementation Design** — **chưa** nhảy vào code cho đến khi các lớp thiết kế dưới đây được chốt (ít nhất ở mức review được).

---

## 1. Giai đoạn hiện tại

```text
Requirement & Architecture Stabilization
```

**Đã có:** business specification, high-level architecture, quyết định công nghệ (xem `MVP-SPEC.md`).

**Chưa đủ để code an toàn:** implementation design (DB, API, module boundary, security flow chi tiết).

---

## 2. Vì sao chưa nên code ngay?

Rules nghiệp vụ đã vượt xa CRUD đơn giản: entitlement, subscription động, media/preview, commerce, ownership PDF vs stream catalog.

Nếu code sớm **không** có ERD / contract ổn định, rủi ro thường gặp:

- Viết lại entity & quan hệ
- Viết lại access logic & entitlement
- Viết lại cấu trúc media / variant
- Viết lại luồng subscription & thanh toán

**Kết luận:** `DB design + domain model ≈ business structure` — cần chốt trước khi scaffold sâu.

---

## 3. Thứ tự đúng (Enterprise / platform)

```text
1. Requirement              ← đã có (MVP-SPEC)
2. Domain Analysis
3. Architecture             ← đã có ở mức high-level
4. Database Design          ← BƯỚC TIẾP THEO ƯU TIÊN CAO NHẤT
5. API Design
6. Module Design
7. Security Flow
8. Sequence / Business Flows
9. Coding Standards
10. THEN Code
```

---

## 4. Bước tiếp theo ưu tiên cao nhất: Database & domain

### 4.1 ERD

Thiết kế entity, quan hệ, ownership, entitlement, cấu trúc media — bám `MVP-SPEC.md` (mua lẻ vs Pro, bundle, refund, PDF vs audio).

### 4.2 Core entities (điểm khởi đầu — sẽ tinh chỉnh khi vẽ ERD)

```text
users
roles (hoặc enum/claim tùy mô hình — chốt trong ERD)
products
product_variants
media_assets
orders
order_items
subscriptions
entitlements
wishlists
payments
```

(Có thể tách thêm bảng: `subscription_plans`, `cart` / `cart_items`, `cms_pages`, `refresh_tokens`, `audit_logs`, v.v. — quyết định trong ERD.)

### 4.3 Domain model

- Aggregate / bounded context (DDD-lite): catalog, commerce, subscription, media, identity, cms.
- Invariant nghiệp vụ (ví dụ: Pro không cấp full PDF nếu chưa mua).

---

## 5. Sau ERD → Module design (backend)

Ánh xạ package/module với trách nhiệm rõ (ví dụ `com.scoreverse`):

| Module | Responsibility |
|--------|------------------|
| `auth` | Login, JWT access/refresh, filter chain |
| `catalog` | Products, variants, metadata, tags, search |
| `media` | Upload, preview pipeline, streaming entrypoints |
| `commerce` | Cart, checkout, VNPay, order, payment |
| `subscription` | Plans, Pro lifecycle, entitlement issuance/revoke |
| `cms` | About, blog, landing sections |
| `analytics` | Reports (có thể sau MVP tùy scope) |
| `common` | Shared config, exceptions, util |

---

## 6. Sau module → API design (contract)

Ví dụ đường hướng (chưa phải spec cuối — cần version + error model + pagination):

```text
POST /auth/login
POST /auth/refresh
GET  /products
GET  /products/{slug}
POST /cart/items
POST /checkout
GET  /media/{id}/stream
```

**Mục tiêu:** frontend/backend đồng bộ contract, giảm rewrite, OpenAPI (hoặc tương đương) nên xuất hiện **trước** code feature lớn.

---

## 7. Business / sequence flows (cần vẽ hoặc mô tả từng bước)

### Checkout (one-time / bundle)

```text
Login
  → Add cart
  → Checkout
  → VNPay redirect
  → Webhook / return URL (chốt trong security + idempotency)
  → Tạo / cập nhật order
  → Tạo entitlement
  → Unlock content
```

### Stream (full audio)

```text
Request stream
  → JWT validation
  → Entitlement + subscription check (Redis/DB — theo MVP-SPEC)
  → Allow / Deny
  → Signed or authorized stream response (range MP3)
```

(Các flow tương tự: refund one-time revoke, subscription renew/cancel, upload → async preview job.)

---

## 8. Security design (chốt trước code nhạy cảm)

- JWT filter, refresh rotation / revoke strategy (nếu có)
- Signed URLs cho download PDF / object private
- Stream authorization + rate limiting
- Webhook VNPay: signature, idempotency, replay

---

## 9. Project structure (sau khi module đã rõ)

Ví dụ backend (chỉ minh họa):

```text
com.scoreverse
 ├── auth
      ├── controller
      ├── service
            ├──impl
      ├── repository
 ├── catalog
 ├── media
 ├── commerce
 ├── subscription
 ├── cms
 ├── common
```

Hai repo: `scoreverse-backend`, `scoreverse-frontend` — cấu trúc thư mục chi tiết chốt cùng module design.

---

## 10. Thứ tự code **sau** khi design đã đủ

### Phase code A — Infrastructure

- Project setup, config env, DB migration tool, Docker (nếu dùng), logging

### Phase code B — Identity / Auth

- Login, access + refresh token, role ADMIN / CUSTOMER

### Phase code C — Catalog

- Product, variant, media asset (metadata + storage key)

### Phase code D — Media pipeline

- Upload, preview generation, stream endpoint

### Phase code E — Commerce

- Cart, checkout, VNPay, order

### Phase code F — Subscription

- Pro plans, entitlement, access validation tập trung

---

## 11. Tài liệu thiết kế trong repo (Draft v1)

Mục lục đầy đủ: [`README.md`](./README.md).

| Document | Priority | File |
|----------|----------|------|
| ERD | Cực cao | [`ERD-DESIGN.md`](./ERD-DESIGN.md) |
| Domain model | Cực cao | [`DOMAIN-MODEL.md`](./DOMAIN-MODEL.md) |
| API contract (tương đương OpenAPI trước code) | Cực cao | [`API-CONTRACT.md`](./API-CONTRACT.md) |
| Sequence / business flows | Cao | [`SEQUENCE-FLOWS.md`](./SEQUENCE-FLOWS.md) |
| Module responsibilities | Cao | [`MODULE-DESIGN.md`](./MODULE-DESIGN.md) |
| Permission / entitlement matrix | Cao | [`PERMISSION-MATRIX.md`](./PERMISSION-MATRIX.md) |
| State machines | Cao | [`STATE-MACHINES.md`](./STATE-MACHINES.md) |
| Security flow | Cao | [`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md) |
| Deployment architecture | Vừa | [`DEPLOYMENT-ARCHITECTURE.md`](./DEPLOYMENT-ARCHITECTURE.md) |
| Coding conventions | Vừa | [`CODING-CONVENTIONS.md`](./CODING-CONVENTIONS.md) |

**Việc còn lại trước code:** review chéo các mục “chốt khi implement” (renew VNPay subscription, đăng ký user self-service, đồng bộ tiền JSON). Sinh **`openapi.yaml`** từ backend khi controller ổn định.

---

## 12. Kết luận

- **`MVP-SPEC.md`** = nền tảng kiến trúc & nghiệp vụ MVP ổn định.
- **Bước đúng tiếp theo:** review bộ design ở bảng trên → chỉnh ERD/API nếu cần.
- **Sau khi design được chốt:** chuyển sang triển khai — xem [`IMPLEMENTATION-DELIVERY-PHASE.md`](./IMPLEMENTATION-DELIVERY-PHASE.md) (**Foundation Setup** trước: project, Docker, Flyway, security base; **không** nhảy thẳng vào feature CRUD). Các phase code gợi ý vẫn nằm ở **mục 10** file này.

Cập nhật bảng mục 11 khi có bản v2 hoặc khi link sang công cụ vẽ ERD bên ngoài (dbdiagram.io, v.v.).

---

*Bổ sung cho giai đoạn stabilization; cập nhật lần đầu: 2026-05-19.*
