# ScoreVerse — API Contract (REST v1, Draft v1)

Dành cho **`scoreverse-backend`**. Frontend **`scoreverse-frontend`** bám contract này. Chi tiết field cuối cùng có thể sinh **OpenAPI 3** từ code sau; đây là **hợp đồng thiết kế** trước khi implement.

---

## 1. Quy ước chung

| Hạng mục | Quy ước |
|----------|---------|
| Base URL | `/api/v1` |
| Content-Type | `application/json` (trừ stream/binary) |
| Auth | Header `Authorization: Bearer <access_token>` |
| Idempotency | `Idempotency-Key` header cho `POST` checkout (khuyến nghị) |
| Thời gian | ISO-8601 UTC (`timestamptz`) |
| Tiền tệ | `VND`; số nguyên hoặc decimal — **thống nhất một kiểu trong JSON** (khuyến nghị integer VND) |
| Lỗi | Envelope Problem Details (RFC 7807) hoặc JSON `{ "code", "message", "details" }` — chốt một kiểu toàn API |

### Pagination (list)

Query: `page` (0-based), `size` (default 20, max 100), `sort` (optional).

Response gợi ý:

```json
{
  "items": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

---

## 2. Auth

| Method | Path | Mô tả | Auth |
|--------|------|--------|------|
| POST | `/auth/login` | Email + password → access + refresh | Public |
| POST | `/auth/refresh` | Refresh token (body hoặc httpOnly cookie — chốt) | Public / refresh only |
| POST | `/auth/logout` | Thu hồi refresh hiện tại | Bearer |
| POST | `/auth/password/forgot` | (Optional MVP) | Public |

**POST `/auth/login`**

Request:

```json
{ "email": "user@example.com", "password": "***" }
```

Response:

```json
{
  "accessToken": "jwt",
  "expiresIn": 900,
  "refreshToken": "opaque-or-jwt",
  "tokenType": "Bearer"
}
```

**JWT claims (access):** `sub` = user id, `role` = `ADMIN` | `CUSTOMER` — không chứa subscription.

---

## 3. User (customer / admin self)

| Method | Path | Mô tả | Auth |
|--------|------|--------|------|
| GET | `/me` | Profile cơ bản | Bearer |
| PATCH | `/me` | Cập nhật profile (optional MVP) | Bearer |

---

## 4. Catalog (public + admin)

### Public

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/products` | Lọc: `q`, `instrument`, `genre`, `difficulty`, `key`, `tag`, pagination |
| GET | `/products/{slug}` | Chi tiết product + variants (giá, sku, preview URLs công khai) |
| GET | `/products/{slug}/variants/{sku}` | (Optional) Chi tiết variant |

### Admin

| Method | Path | Mô tả |
|--------|------|--------|
| POST | `/admin/products` | Tạo product |
| PATCH | `/admin/products/{id}` | Cập nhật |
| POST | `/admin/products/{id}/variants` | Thêm variant |
| PATCH | `/admin/variants/{id}` | Sửa giá, thuộc tính search |
| POST | `/admin/products/{id}/publish` | Publish |
| POST | `/admin/products/{id}/unpublish` | Unpublish |

**Role:** `ADMIN` cho mọi `/admin/**`.

---

## 5. Media

### Admin upload (high-level)

| Method | Path | Mô tả |
|--------|------|--------|
| POST | `/admin/variants/{id}/media/upload-url` | Trả presigned PUT (nếu client upload thẳng S3) |
| POST | `/admin/variants/{id}/media` | Hoặc multipart upload qua server |

### Public / authenticated preview

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/media/{assetId}/preview` | Ảnh preview / redirect CDN (public) |

### Protected

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/media/{assetId}/stream` | Full audio MP3, **Range** supported — Bearer + entitlement |
| GET | `/media/{assetId}/download` | PDF full đã mua — Bearer + entitlement + signed redirect hoặc proxied |

Response stream: `200` + `Accept-Ranges: bytes`, `Content-Type: audio/mpeg`.

**Lỗi thường gặp:** `403` không đủ quyền; `404` asset không tồn tại hoặc không publish.

---

## 6. Wishlist

| Method | Path | Mô tả | Auth |
|--------|------|--------|------|
| GET | `/wishlist` | Danh sách variant | Customer |
| PUT | `/wishlist/{variantId}` | Thêm | Customer |
| DELETE | `/wishlist/{variantId}` | Xóa | Customer |

---

## 7. Commerce

| Method | Path | Mô tả | Auth |
|--------|------|--------|------|
| GET | `/cart` | Giỏ hiện tại | Customer |
| POST | `/cart/items` | Body `{ "variantId", "quantity" }` | Customer |
| PATCH | `/cart/items/{lineId}` | Đổi quantity | Customer |
| DELETE | `/cart/items/{lineId}` | Xóa line | Customer |
| POST | `/checkout` | Tạo order + trả `{ "orderId", "paymentId", "vnpayPaymentUrl" }` | Customer |
| GET | `/orders` | Lịch sử | Customer |
| GET | `/orders/{id}` | Chi tiết + trạng thái | Customer |
| POST | `/admin/orders/{id}/refund` | (Nếu MVP) Admin refund | Admin |

---

## 8. Subscription (Pro)

| Method | Path | Mô tả | Auth |
|--------|------|--------|------|
| GET | `/subscription/plans` | Public danh sách plan active | Public |
| POST | `/subscription/checkout` | Body `{ "planCode" }` → URL thanh toán VNPay cho kỳ đầu | Customer |
| GET | `/subscription/me` | Trạng thái subscription hiện tại | Customer |
| POST | `/subscription/cancel` | Cancel at period end | Customer |

---

## 9. VNPay callback (backend)

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/payments/vnpay/return` | Browser return — redirect frontend với query params |
| POST | `/payments/vnpay/ipn` | IPN server-to-server — **idempotent** |

*(Đường dẫn chính xác có thể khớp tài liệu VNPay — giữ version trong code.)*

---

## 10. CMS (public + admin)

| Method | Path | Mô tả |
|--------|------|--------|
| GET | `/cms/pages/{slug}` | Trang public published |
| GET | `/admin/cms/pages` | List | Admin |
| POST/PATCH | `/admin/cms/pages` | CRUD | Admin |

---

## 11. Mã lỗi gợi ý (business)

| Code | HTTP | Ý nghĩa |
|------|------|---------|
| `AUTH_INVALID` | 401 | Sai credential / token |
| `AUTH_FORBIDDEN` | 403 | Role không đủ |
| `CART_EMPTY` | 400 | Checkout giỏ trống |
| `VARIANT_NOT_AVAILABLE` | 400 | Unpublished / hết hàng (nếu có stock) |
| `PAYMENT_PENDING` | 409 | Order chưa paid |
| `ENTITLEMENT_DENIED` | 403 | Stream/download từ chối |
| `RATE_LIMITED` | 429 | Quá giới hạn request |

---

## 12. OpenAPI

Sau khi controller ổn định: sinh `openapi.yaml` từ **springdoc-openapi** hoặc tương đương; đặt trong repo backend hoặc publish artifact CI.

---

*Bản nháp v1 — 2026-05-19.*
