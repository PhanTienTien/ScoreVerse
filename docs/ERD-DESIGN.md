# ScoreVerse — ERD & Database Design (Official v1)

Bám [`MVP-SPEC.md`](./MVP-SPEC.md): hai repo tách nhau; đây là **mô hình dữ liệu chính thức cho `scoreverse-backend`** (PostgreSQL).

**Đã triển khai Flyway:** `scoreverse-backend/src/main/resources/db/migration/V1`–`V5` (xem [`scoreverse-backend/README.md`](../scoreverse-backend/README.md)).

---

## 1. Nguyên tắc

- **Quyền truy cập** không lưu “sự thật” trong JWT — bảng `subscriptions`, `entitlements` + cache Redis là nguồn kiểm tra stream/download.
- **Entitlement:** `permission` + `resource_scope` (không map cứng theo `media_type` trong code UI).
- **Giá:** theo **variant** (`product_variants.price_*`).
- **Media:** gắn `product_id`; `variant_id` **NULL** = dùng chung cho mọi variant của product; **NOT NULL** = override / bổ sung cho variant đó (resolve trong service: variant-specific trước, fallback product-level).

---

## 2. Sơ đồ ERD (Mermaid)

### 2.1 Identity & session

```mermaid
erDiagram
  users ||--o{ refresh_tokens : has
  users {
    uuid id PK
    varchar email UK
    varchar password_hash
    varchar role "ADMIN, CUSTOMER"
    varchar status "ACTIVE, DISABLED"
    timestamptz created_at
    timestamptz updated_at
  }
  refresh_tokens {
    uuid id PK
    uuid user_id FK
    varchar token_hash UK
    timestamptz expires_at
    timestamptz revoked_at
    varchar user_agent
    timestamptz created_at
  }
```

### 2.2 Catalog, variant, tag, media

```mermaid
erDiagram
  products ||--o{ product_variants : contains
  products ||--o{ product_tags : tagged
  tags ||--o{ product_tags : used
  products ||--o{ media_assets : owns
  product_variants ||--o{ media_assets : overrides

  products {
    uuid id PK
    varchar slug UK
    varchar title
    text description
    varchar product_type "SHEET_MUSIC, AUDIO, BUNDLE, VIDEO_STUB, COURSE_STUB"
    varchar status "DRAFT, PUBLISHED, ARCHIVED"
    varchar visibility "PUBLIC, HIDDEN"
    boolean preview_enabled
    tsvector search_vector "optional generated"
    timestamptz created_at
    timestamptz updated_at
  }
  product_variants {
    uuid id PK
    uuid product_id FK
    varchar sku UK
    varchar title
    numeric price_amount
    varchar currency "VND"
    varchar instrument
    varchar genre
    varchar difficulty
    varchar musical_key
    int sort_order
    timestamptz created_at
  }
  tags {
    uuid id PK
    varchar name UK
  }
  product_tags {
    uuid product_id FK
    uuid tag_id FK
  }
  media_assets {
    uuid id PK
    uuid product_id FK
    uuid variant_id FK "nullable"
    varchar media_type "PDF_ORIGINAL, PDF_PREVIEW_PAGE, AUDIO_PREVIEW, AUDIO_FULL, THUMBNAIL, IMAGE_PREVIEW"
    varchar storage_key
    varchar public_url "nullable CDN preview"
    int duration_seconds "nullable"
    jsonb preview_config "nullable, per-track audio clip"
    varchar processing_status "PENDING, READY, FAILED"
    timestamptz created_at
  }
```

### 2.3 Commerce

```mermaid
erDiagram
  users ||--o{ carts : owns
  carts ||--o{ cart_items : contains
  product_variants ||--o{ cart_items : references
  users ||--o{ orders : places
  orders ||--o{ order_items : contains
  product_variants ||--o{ order_items : references
  orders ||--o{ payments : has

  carts {
    uuid id PK
    uuid user_id FK
    timestamptz updated_at
  }
  cart_items {
    uuid id PK
    uuid cart_id FK
    uuid variant_id FK
    int quantity
    timestamptz created_at
  }
  orders {
    uuid id PK
    varchar order_number UK
    uuid user_id FK
    varchar status "see STATE-MACHINES"
    numeric total_amount
    varchar currency
    timestamptz created_at
    timestamptz paid_at
  }
  order_items {
    uuid id PK
    uuid order_id FK
    uuid variant_id FK
    varchar line_type "VARIANT, BUNDLE_CHILD"
    uuid bundle_product_id FK "nullable when line is child of bundle"
    int quantity
    numeric unit_price
  }
  payments {
    uuid id PK
    uuid order_id FK
    varchar gateway "VNPAY"
    varchar gateway_txn_ref UK
    varchar status
    numeric amount
    jsonb raw_payload "store minimal audit fields"
    timestamptz created_at
  }
```

**Bundle (MVP):** `products.product_type = BUNDLE`; bảng `bundle_items` liệt kê variant con được unlock.

```mermaid
erDiagram
  products ||--o{ bundle_items : bundle_of
  product_variants ||--o{ bundle_items : included

  bundle_items {
    uuid bundle_product_id FK
    uuid child_variant_id FK
    int sort_order
  }
```

### 2.4 Subscription & entitlement

```mermaid
erDiagram
  subscription_plans ||--o{ subscriptions : defines
  users ||--o{ subscriptions : has
  users ||--o{ entitlements : receives

  subscription_plans {
    uuid id PK
    varchar code UK "PRO_MONTHLY, PRO_YEARLY"
    varchar name
    varchar billing_interval "MONTH, YEAR"
    numeric price_amount
    varchar currency
    boolean active
  }
  subscriptions {
    uuid id PK
    uuid user_id FK
    uuid plan_id FK
    varchar status "ACTIVE, CANCELLED, EXPIRED"
    timestamptz current_period_start
    timestamptz current_period_end
    boolean cancel_at_period_end
    timestamptz created_at
  }
  entitlements {
    uuid id PK
    uuid user_id FK
    varchar permission "FULL_PDF, FULL_AUDIO_PRODUCT, FULL_AUDIO_CATALOG"
    varchar resource_type "PRODUCT, VARIANT, BUNDLE, CATALOG"
    uuid resource_id "nullable for CATALOG-wide"
    varchar source_type "ORDER, SUBSCRIPTION, ADMIN"
    uuid source_id "order_id or subscription_id"
    timestamptz valid_from
    timestamptz valid_until "null = perpetual purchase"
    timestamptz revoked_at
    timestamptz created_at
  }
```

**Gợi ý mapping MVP:**

| Nghiệp vụ | `permission` | `resource_type` | `resource_id` |
|-----------|--------------|-----------------|---------------|
| Đã mua PDF + audio bài | `FULL_PDF` + `FULL_AUDIO_PRODUCT` (hoặc gộp một permission tùy code) | `VARIANT` hoặc `PRODUCT` | id tương ứng |
| Pro catalog audio | `FULL_AUDIO_CATALOG` | `CATALOG` | `NULL` |
| Bundle unlock | Nhiều dòng entitlement cho từng `VARIANT` con, `source_type=ORDER`, cùng `source_id` | | |

(Có thể chuẩn hóa chỉ còn 2–3 mã `permission` cố định trong enum DB — chốt khi implement.)

### 2.5 Wishlist, CMS, job

```mermaid
erDiagram
  users ||--o{ wishlist_items : saves
  product_variants ||--o{ wishlist_items : referenced
  cms_pages {
    uuid id PK
    varchar slug UK
    varchar page_type "ABOUT, BLOG, LANDING"
    varchar title
    text body
    jsonb metadata "hero, sections"
    boolean published
    timestamptz published_at
    timestamptz updated_at
  }
  wishlist_items {
    uuid user_id FK
    uuid variant_id FK
    timestamptz created_at
  }
  media_processing_jobs {
    uuid id PK
    uuid media_asset_id FK
    varchar job_type "PDF_PREVIEW, WATERMARK_PURCHASE_PDF"
    varchar status "QUEUED, RUNNING, DONE, FAILED"
    text error_message
    timestamptz created_at
    timestamptz finished_at
  }
```

---

## 3. Chỉ mục (index) gợi ý

| Bảng | Index | Lý do |
|-------|--------|--------|
| `products` | `(status, visibility)`, `slug` | List public catalog |
| `product_variants` | `(product_id)`, `sku` | Join + checkout |
| `media_assets` | `(product_id, variant_id, media_type)` | Resolve asset |
| `orders` | `(user_id, created_at DESC)` | Lịch sử |
| `payments` | `(gateway_txn_ref)` | Idempotent webhook |
| `entitlements` | `(user_id, permission, resource_type, resource_id)` WHERE `revoked_at IS NULL` | Access check |
| `subscriptions` | `(user_id, status)` | Pro active lookup |

---

## 4. Ràng buộc & quy ước

- **Tiền tệ:** MVP **VND**; lưu `numeric(18,2)` hoặc integer xu — chốt một chuẩn trong migration.
- **Soft delete:** tùy chọn `deleted_at` trên `products` / `cms_pages` — nếu không dùng thì `ARCHIVED`.
- **Idempotency:** `payments.gateway_txn_ref` unique; xử lý IPN VNPay không double-apply entitlement.
- **Audit admin (tùy MVP):** có thể thêm `audit_logs` sau; không bắt buộc trong v1 ERD.

---

## 5. Quyết định đã chốt (Official v1)

| Chủ đề | Quyết định |
|--------|------------|
| **Role** | Cột `users.role` — **không** bảng `roles` riêng |
| **Tiền** | `BIGINT` VND (số nguyên) trên variant / order / payment / plan |
| **Soft delete** | `products.status = ARCHIVED` — không `deleted_at` ở MVP |
| **Entitlement** | **Một dòng một permission**; unique partial index khi `revoked_at IS NULL` |
| **Bundle unlock** | Grant nhiều entitlement `VARIANT` con (cùng `source_id` = order) |
| **Subscription renew** | `orders.order_type = SUBSCRIPTION` + `payments.order_id`; chưa có `subscription_invoices` |
| **Media inheritance** | `media_assets.variant_id` NULL = product-level; NOT NULL = variant override |
| **Pro status** | `subscriptions.status` gồm `PENDING_PAYMENT` |

### Còn mở (Phase B+)

- Self-register vs admin-only user creation
- Trigger/function cập nhật `products.search_vector` (hiện cột read-only trong JPA)

---

*Bản nháp v1 — 2026-05-19. Official v1 + Flyway: 2026-05-20.*
