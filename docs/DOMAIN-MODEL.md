# ScoreVerse — Domain Model (DDD-lite, Official v1)

Bám [`MVP-SPEC.md`](./MVP-SPEC.md) và [`ERD-DESIGN.md`](./ERD-DESIGN.md). Mục tiêu: **ranh giới module**, **aggregate**, **invariant** trước khi cắt package code.

---

## 1. Bounded contexts (MVP)

| Context | Trách nhiệm chính | Giao tiếp với context khác |
|---------|-------------------|----------------------------|
| **Identity** | User, credential, refresh token, role | Xuất `UserId`, `Role` cho security |
| **Catalog** | Product, variant, tag, trạng thái publish, search | Đọc metadata cho commerce/media |
| **Media** | Upload, storage key, pipeline preview, trạng thái job | Nhận `variantId`/`productId` từ catalog; phát stream/download qua policy |
| **Commerce** | Cart, checkout, order, payment (VNPay), refund one-time | Sau thanh toán thành công → phát sự kiện / gọi application service **cấp entitlement** |
| **Subscription** | Plan Pro, subscription lifecycle, entitlement catalog audio | Đọc payment success (VNPay) cho renew; invalidate Redis cache |
| **Entitlement** (có thể gộp module `subscription` hoặc tách) | Grant/revoke, query “user có quyền gì” | Được gọi bởi media stream & PDF download |
| **CMS** | Trang About, Blog, Landing | Độc lập commerce |
| **Analytics** | (Sau MVP hoặc tối thiểu) — không bắt buộc aggregate phức tạp v1 | Đọc read-model từ DB |

**Quy tắc phụ thuộc:** `catalog` không phụ thuộc `commerce`. `commerce` phụ thuộc `catalog` (giá, variant). `media` phụ thuộc `catalog` (định danh asset). `subscription` + `commerce` cùng ghi `entitlement` qua **application layer** orchestration (tránh circular domain).

---

## 2. Aggregates đề xuất

### 2.1 Identity — **User** (aggregate root)

- **Root:** `User`
- **Entity con:** `RefreshToken` (hoặc value object lưu hash)
- **Invariant:**
  - Email unique, định dạng hợp lệ.
  - `role ∈ {ADMIN, CUSTOMER}`.
  - User `DISABLED` → từ chối refresh & access token mới.

### 2.2 Catalog — **Product** (aggregate root)

- **Root:** `Product`
- **Entity con:** `ProductVariant`, `ProductTag`, (tuỳ chọn) `BundleItem` khi `productType=BUNDLE`
- **Invariant:**
  - `slug` unique khi publish.
  - Variant: `price_amount ≥ 0`, `sku` unique toàn hệ thống (hoặc unique theo product — chốt một).
  - `BUNDLE` phải có ≥ 1 `BundleItem` trước khi publish.
  - Không publish nếu thiếu media tối thiểu (ví dụ: chưa có `AUDIO_PREVIEW` / `PDF` tùy rule MVP — chốt rule tối thiểu trong service).

### 2.3 Media — **MediaAsset** hoặc **VariantMediaProfile** (aggregate root tùy chọn)

**Đề xuất MVP:** root là **MediaAsset** thuộc về product (và optional variant), vì pipeline cập nhật từng file.

- **Invariant:**
  - `processing_status` chuyển `PENDING → READY | FAILED`.
  - Không expose `storage_key` gốc ra API public — chỉ URL đã kiểm soát / signed.

### 2.4 Commerce — **Cart**, **Order**

**Cart** (root)

- Một `Cart` active per user (hoặc per session — MVP: **per user**).
- **Invariant:** `quantity ≥ 1`; chỉ thêm variant **PUBLISHED**.

**Order** (root)

- **Entity con:** `OrderItem`, liên kết `Payment`
- **Invariant:**
  - Tổng line phải khớp `total_amount` (tính tại checkout).
  - Chuyển trạng thái theo [`STATE-MACHINES.md`](./STATE-MACHINES.md).
  - Thanh toán thành công **một lần** (idempotent theo `gateway_txn_ref`).

### 2.5 Subscription — **Subscription** (root)

- **Invariant:**
  - `current_period_end > current_period_start`.
  - `CANCELLED` vẫn **ACTIVE** đến hết kỳ (`cancel_at_period_end`).
  - Renew: kéo dài `current_period_*`, không tạo entitlement trùng chồng lấn (update hoặc replace có version).

### 2.6 Entitlement — **Entitlement** (root từng dòng hoặc nhóm grant)

- **Invariant:**
  - `revoked_at` set → quyền không còn hiệu lực ngay (refund one-time).
  - `valid_until` null = vĩnh viễn (purchase); subscription có `valid_until` theo kỳ.
  - Không có hai dòng “active” trùng hoàn toàn (unique partial index có thể dùng).

---

## 3. Domain services (ứng dụng, không nhất thiết là một class)

| Service | Input | Output / side effect |
|---------|--------|----------------------|
| `AccessDecisionService` | `userId`, hành động (STREAM_FULL_AUDIO, DOWNLOAD_FULL_PDF), `variantId` | Allow/Deny (đọc subscription + entitlement + product visibility) |
| `CheckoutService` | `userId`, cart | `Order` PENDING + URL thanh toán VNPay |
| `PaymentWebhookHandler` | IPN payload | Cập nhật `Payment`, `Order` → grant entitlement / kích hoạt subscription |
| `PreviewPipelineService` | `MediaAsset` PDF gốc | Sinh preview assets, cập nhật status |

---

## 4. Invariant nghiệp vụ then chốt (từ MVP-SPEC)

1. **Pro không cấp full PDF** nếu user chưa có entitlement `FULL_PDF` cho product/variant đó.
2. **Guest:** chỉ preview; mọi checkout từ chối nếu chưa authenticated.
3. **Full audio catalog** chỉ khi subscription `ACTIVE` và trong kỳ **hoặc** ownership full audio của variant đó.
4. **Refund one-time:** revoke entitlement gắn `source_id = order_id` ngay.
5. **Bundle:** một order line bundle → grant đủ entitlement cho mọi child variant (hoặc một bundle scope nếu đổi thiết kế — hiện ERD đề xuất multi-grant).

---

## 5. Sự kiện domain (tùy chọn triển khai)

Có thể dùng **Spring ApplicationEvent** nội bộ (không cần broker MVP):

- `OrderPaid`
- `OrderRefunded`
- `SubscriptionActivated` / `SubscriptionExpired`
- `MediaProcessingCompleted`

Lợi ích: tách `commerce` khỏi logic grant entitlement trong cùng một method dài.

---

## 6. Read model vs write model

- **MVP:** một schema PostgreSQL; “read model” có thể là query + cache Redis (subscription flag), không bắt buột CQRS tách DB.

---

**JPA mapping (Phase A):** `scoreverse-backend/src/main/java/com/scoreverse/**/domain/*Entity.java` — chưa có application services.

---

*Bản nháp v1 — 2026-05-19. Entity scaffold: 2026-05-20.*
