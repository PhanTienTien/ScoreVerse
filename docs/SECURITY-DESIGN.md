# ScoreVerse — Security Design (Draft v1)

Bám [`MVP-SPEC.md`](./MVP-SPEC.md) (JWT ngắn, subscription không tin từ JWT), [`API-CONTRACT.md`](./API-CONTRACT.md), [`PERMISSION-MATRIX.md`](./PERMISSION-MATRIX.md).

---

## 1. Mục tiêu bảo mật MVP

- Bảo vệ **tài sản số** (PDF, full MP3) khỏi URL tĩnh lộ và scrape hàng loạt.
- **Toàn vẹn thanh toán** VNPay (chữ ký, idempotency).
- **Giảm rủi ro** token bị lộ (access ngắn, refresh có thể thu hồi).

---

## 2. Authentication — JWT access

| Hạng mục | Quy ước |
|----------|---------|
| Thuật toán | RS256 (khuyến nghị) hoặc HS256 nếu MVP đơn giản — chốt trước prod |
| TTL | ~**15 phút** |
| Claims tối thiểu | `sub` (user id), `role` (`ADMIN` \| `CUSTOMER`), `iat`, `exp`, `jti` (optional) |
| **Không** đưa | subscription, entitlement, PII nhạy cảm |

**Filter chain Spring Security:** matcher `/api/v1/**` trừ danh sách public (`/auth/login`, `/auth/refresh`, `GET /products`, `GET /cms/**`, v.v.).

---

## 3. Refresh token

| Hạng mục | Quy ước |
|----------|---------|
| TTL | **7–30 ngày** (chốt số) |
| Lưu DB | **Hash** (SHA-256) của token opaque; không lưu plaintext |
| Rotation | Khuyến nghị: mỗi lần refresh trả refresh mới + invalidate cũ (phát hiện reuse = revoke family) |
| Logout | Set `revoked_at` trên refresh record |

**Transport:** httpOnly Secure cookie **hoặc** body JSON — **chốt một** cho frontend Next.js (cookie giảm XSS đánh cắp token nhưng cần CSRF policy rõ).

---

## 4. Authorization — tách khỏi JWT

- Mọi **stream / download** protected: sau `JwtAuthenticationFilter`, gọi **AccessDecisionService** đọc **Redis cache** (subscription snapshot) + **DB entitlements** khi cache miss / doubt.
- **ADMIN** bypass theo endpoint `/admin/**` + role check.

**Redis key gợi ý:** `sub:{userId}:active` → `{ "pro": true, "until": "..." }` TTL ngắn (60–120s) để cân bằng freshness vs DB load.

---

## 5. Signed URL & object storage

| Loại object | Truy cập |
|-------------|----------|
| PDF gốc, MP3 full | **Private bucket**; không public ACL |
| Preview ảnh, thumbnail | Public-read qua CDN hoặc signed dài hạn (tùy) |

**Download / stream:**

- **Option A:** Backend **proxy** stream (kiểm quyền rồi pipe từ S3) — đơn giản, tải server.
- **Option B:** **Presigned GET** TTL 60–300s sau khi authorize — giảm tải CPU backend.

**MVP:** chọn một; presigned thường scale tốt hơn.

---

## 6. VNPay

- **Verify chữ ký** (secure hash) trên IPN và return URL.
- **Idempotency:** `gateway_txn_ref` unique; nếu IPN lặp → trả success đã xử lý, không double-grant.
- **Số tiền / mã đơn:** đối chiếu `Payment` + `Order` trước khi set `PAID`.
- **IP allowlist** (nếu VNPay công bố IP) — tùy tài liệu mới nhất.
- **Logging:** không log full PAN/sensitive; log `txnRef`, `orderId`, `responseCode`.

---

## 7. Rate limiting

- **Bucket4j** / API Gateway / Nginx `limit_req` — tối thiểu: login, stream, IPN.
- Trả `429` + `Retry-After` khi có thể.

---

## 8. Headers & CORS

- **CORS:** chỉ origin frontend production + localhost dev.
- **Security headers:** `X-Content-Type-Options`, `X-Frame-Options` / CSP (Next.js có thể lo phần FE).

---

## 9. Secrets & config

- Không commit `.env`; dùng biến môi trường / secret manager trên cloud.
- Rotate JWT signing key có kế hoạch (RS256 kid).

---

## 10. Audit (khuyến nghị giai đoạn sớm)

- Log admin: publish/unpublish, refund, delete media — bảng `audit_logs` hoặc structured log tập trung.

---

*Bản nháp v1 — 2026-05-19.*
