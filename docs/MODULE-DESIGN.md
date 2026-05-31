# ScoreVerse — Module Design (Backend, Draft v1)

Áp dụng cho repo **`scoreverse-backend`**, modular monolith. Bám [`MVP-SPEC.md`](./MVP-SPEC.md), [`DOMAIN-MODEL.md`](./DOMAIN-MODEL.md), [`ERD-DESIGN.md`](./ERD-DESIGN.md).

---

## 1. Cấu trúc package đề xuất

```text
com.scoreverse
├── ScoreverseApplication.java
├── common
│   ├── config
│   ├── exception
│   ├── web (problem+json, pagination)
│   └── util
├── auth
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── catalog
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── media
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── commerce
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── subscription
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
├── entitlement
│   ├── application
│   ├── domain
│   └── infrastructure
├── cms
│   ├── api
│   ├── application
│   ├── domain
│   └── infrastructure
└── analytics        (optional stub / minimal for MVP)
```

**Lưu ý:** `api` = REST controller + DTO request/response; `application` = use case / service; `domain` = entity, value object, domain service; `infrastructure` = JPA, Redis, S3 client, VNPay client.

---

## 2. Trách nhiệm chi tiết

### `common`

- Exception hierarchy, `ErrorCode` enum.
- **API versioning:** base path `/api/v1`.
- Pagination (`page`, `size`, `sort`) và response envelope (xem [`API-CONTRACT.md`](./API-CONTRACT.md)).

### `auth`

- Đăng ký / đăng nhập (nếu MVP có self-register hoặc chỉ admin tạo user — **chốt product**).
- Phát hành access JWT (~15m) + refresh token (hash lưu DB).
- Thu hồi refresh, rotate (theo [`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md)).
- **Không** chứa logic entitlement.

### `catalog`

- CRUD product/variant/tag (admin).
- Public list/detail theo `status`, `visibility`.
- Search/filter: instrument, genre, difficulty, key, tags + full-text (PostgreSQL).
- Slug SEO, không đa ngôn ngữ MVP.

### `media`

- Presigned upload hoặc upload qua backend (chốt bảo mật / kích thước file).
- Ghi `media_assets`, enqueue job preview (Spring `@Async` MVP).
- Endpoint **stream** và **signed download** — gọi `entitlement` / `AccessDecisionService` trước khi trả bytes hoặc redirect signed URL.

### `commerce`

- Cart CRUD theo user.
- Checkout: tạo `Order` + `Payment` pending + URL VNPay.
- IPN / return handler: **idempotent**, cập nhật order, gọi **grant entitlement** (application orchestration).
- Refund (nếu MVP hỗ trợ): revoke entitlement.

### `subscription`

- CRUD `subscription_plans` (admin).
- User subscribe / renew / cancel (cancel at period end).
- Tích hợp VNPay cho **subscription billing** (chi tiết luồng renew — bổ sung khi chốt thanh toán định kỳ).
- Invalidate Redis cache subscription sau thay đổi.

### `entitlement`

- Grant / revoke API nội bộ (không public cho client — chỉ gọi từ `commerce`, `subscription`, admin).
- Query: `hasPermission(userId, permission, resource)`.
- Có thể publish cache warming.

### `cms`

- CRUD page/blog/landing (admin); public GET theo slug.

### `analytics` (tùy)

- Ghi nhận play event / order metrics — có thể defer sau MVP tối thiểu.

---

## 3. Ma trận phụ thuộc cho phép (→ = phụ thuộc)

```text
auth        → common
catalog     → common
media       → common, catalog, entitlement
commerce    → common, catalog, entitlement, (subscription nếu gói kết hợp)
subscription→ common, entitlement
entitlement → common, (catalog chỉ id reference — tránh cycle: dùng UUID, không inject catalog service ngược)
cms         → common
analytics   → common, (read-only queries)
```

**Cấm:** `catalog` → `commerce`. `entitlement` → `media`.

---

## 4. Giao tiếp giữa module

- Ưu tiên **interface trong `application` hoặc `domain`** + implement infrastructure; hoặc **application event** sau `OrderPaid`.
- Tránh **Feign/HTTP nội bộ** trong cùng monolith.

---

## 5. Config & profile

- `application-dev.yml`, `application-prod.yml`.
- Feature flag (optional): bật/tắt analytics.

---

*Bản nháp v1 — 2026-05-19.*
