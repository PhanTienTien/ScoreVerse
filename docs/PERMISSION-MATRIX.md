# ScoreVerse — Permission & Entitlement Matrix (Draft v1)

Bám [`MVP-SPEC.md`](./MVP-SPEC.md). Ma trận này mô tả **hành vi mong đợi**; enforcement thực tế ở `AccessDecisionService` + endpoint cụ thể.

**Ký hiệu:** ✅ cho phép · 🔶 preview / giới hạn · ❌ từ chối · — không áp dụng

---

## 1. Theo actor & tài nguyên

| Tài nguyên / hành động | Guest | Customer (chưa Pro, chưa mua) | Customer + Pro active | Customer đã mua variant | ADMIN |
|------------------------|-------|--------------------------------|-------------------------|------------------------|-------|
| Xem list/detail product public | ✅ | ✅ | ✅ | ✅ | ✅ |
| Xem preview PDF (ảnh/CDN) | 🔶 | 🔶 | 🔶 | 🔶 | ✅ |
| Nghe audio preview | 🔶 | 🔶 | 🔶 | 🔶 | ✅ |
| Stream **full** audio (catalog) | ❌ | ❌ | ✅ | ✅ (owned) | ✅ |
| Download **full** PDF | ❌ | ❌ | ❌ | ✅ | ✅ |
| Thêm giỏ / checkout | ❌ | ✅ | ✅ | ✅ | — |
| Wishlist | ❌ | ✅ | ✅ | ✅ | — |
| Quản trị catalog/media/cms | ❌ | ❌ | ❌ | ❌ | ✅ |

**Ghi chú:** “Customer đã mua variant” có **full PDF + full audio** vĩnh viễn theo spec; Pro chỉ thêm **full stream toàn catalog** chứ không mở PDF nếu chưa mua.

---

## 2. Theo entitlement permission (gợi ý mã)

| `permission` (ví dụ) | Ý nghĩa nghiệp vụ |
|------------------------|-------------------|
| `FULL_AUDIO_CATALOG` | Pro trong kỳ — stream mọi bài published |
| `FULL_AUDIO_VARIANT` | Đã mua — stream full audio của variant đó (trùng hiệu lực với owned) |
| `FULL_PDF_VARIANT` | Đã mua — download PDF đầy đủ (watermark user) |

Có thể gộp `FULL_AUDIO_VARIANT` vào một loại `FULL_AUDIO_PRODUCT` nếu bán theo product — **chốt theo ERD** (resource id là variant hay product).

---

## 3. Ma trận endpoint (tóm tắt)

| Endpoint nhóm | Guest | Customer | Admin |
|-----------------|-------|----------|-------|
| `GET /api/v1/products**` | ✅ public | ✅ | ✅ |
| `GET /api/v1/media/*/preview` | ✅ nếu public | ✅ | ✅ |
| `GET /api/v1/media/*/stream` | ❌ | Bearer + entitlement | ✅ bypass hoặc impersonate test |
| `GET /api/v1/media/*/download` (PDF full) | ❌ | Bearer + `FULL_PDF_*` | ✅ |
| `/cart`, `/checkout`, `/orders` | ❌ | ✅ owner | — |
| `/subscription/**` | plans public | ✅ self | admin override tùy policy |
| `/admin/**` | ❌ | ❌ | `role=ADMIN` |

---

## 4. Quy tắc ưu tiên khi evaluate (gợi ý thuật toán)

1. Nếu **ADMIN** và endpoint admin → allow (theo policy nội bộ).
2. Với **stream full audio** của variant `V`:
   - Cho phép nếu có entitlement `FULL_AUDIO_CATALOG` **active trong kỳ** **HOẶC** entitlement owned `FULL_AUDIO*` trên `V` (hoặc product cha).
3. Với **download PDF** của asset gắn `V`:
   - Cho phép chỉ khi entitlement `FULL_PDF*` active và **không** `revoked_at`.
4. **Luôn** kiểm tra `product.status == PUBLISHED` và visibility (trừ admin).

---

## 5. Rate limiting (gợi ý)

| Endpoint | Gợi ý |
|-----------|--------|
| `/auth/login` | Chặt theo IP + email (chống brute force) |
| `/media/*/stream` | Theo `userId` + `assetId` (chống scrape) |
| `/payments/vnpay/ipn` | Theo IP VNPay + idempotent body |

Chi tiết trong [`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md).

---

*Bản nháp v1 — 2026-05-19.*
