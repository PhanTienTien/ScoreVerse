# ScoreVerse — MVP Specification (Single Source of Truth)

Tài liệu này tổng hợp **quyết định đã chốt** cho Phase 1 (MVP) và ranh giới với tương lai. Khi có thay đổi, cập nhật file này và ghi rõ ngày / lý do.

---

## 1. Bản chất sản phẩm

- **Loại hệ thống:** Single-owner Digital Music Content **Commerce** + **Subscription** Platform (không phải “web bán PDF” đơn thuần).
- **Chủ thể:** Một composer / admin; customer là người dùng cuối.
- **Định hướng dài hạn:** Mở rộng video, khóa học — MVP **không** build sâu các phần đó.

### Actor

| Actor | Mô tả ngắn |
|--------|------------|
| **ADMIN** | Composer — CRUD catalog, media, preview, orders, thống kê cơ bản, subscription (quản trị). |
| **CUSTOMER** | User đã đăng nhập — preview, mua, Pro, wishlist, lịch sử, tải nội dung đã sở hữu. |
| **GUEST** | Chỉ nội dung public — preview PDF/audio **không** cần login; **mua bắt buộc sau khi login** (xem mục 2). |

---

## 2. Thị trường & thanh toán

### Phase 1

- **Thị trường:** Chỉ **Việt Nam**.
- **Cổng thanh toán:** Chỉ **VNPay** (tránh đa gateway: webhook, refund, đối soát, sandbox effort).

### Phase 2 (dự kiến)

- Thêm **Momo**, **ZaloPay** khi cần.

### Quốc tế

- **Stripe** chỉ khi có khách quốc tế thật và/hoặc recurring subscription phức tạp hơn mức MVP VN.

### Guest checkout

- **Không** hỗ trợ guest checkout.
- **Luồng chuẩn:** Đăng nhập / đăng ký **trước** khi thanh toán — vì entitlement, lịch sử mua, subscription và quyền truy cập media đều gắn **account ownership**.

---

## 3. Mô hình giá & quyền sở hữu

### Song song hai kênh

1. **One-time purchase** (mua lẻ / bundle).
2. **Pro subscription** (monthly / yearly).

### One-time purchase

- Với sản phẩm (hoặc bundle) đã mua: **full PDF + full audio**, **vĩnh viễn** (ownership).
- **Bundle:** Mua bundle → **unlock toàn bộ item** trong bundle (dễ hiểu, entitlement đơn giản).

### Pro subscription

- **Full audio — streaming toàn catalog** (xem mục 9 — MVP: Pro == full catalog audio).
- **Không** bao gồm download / full quyền **PDF**; PDF full chỉ qua **mua**.

### Trial

- **Không** trial ở MVP (tránh abuse + lifecycle phức tạp).

### Refund & hủy

| Loại | Hành vi |
|------|---------|
| **Refund one-time** | Thu hồi entitlement **ngay**. |
| **Cancel subscription** | Còn hiệu lực **đến hết chu kỳ đã thanh toán** (chuẩn SaaS), **không** revoke sớm. |

---

## 4. PDF & audio — semantics MVP

| Trạng thái user | PDF | Full audio (catalog) |
|-----------------|-----|----------------------|
| **Guest** | Preview (pipeline mục 5) | Preview (cấu hình theo bài) |
| **Pro (active)** | Vẫn preview trừ khi đã mua bài đó | **Full stream** toàn catalog |
| **Đã mua bài** | **Full PDF** (+ watermark nhẹ theo user/email khi tải) | **Full** (owned) |

- **MVP:** Pro **đồng nghĩa** “full audio streaming catalog” — **không** phân tầng PRO+/VIP/bitrate/offline trên subscription ở giai đoạn này (để lại sau).

---

## 5. Preview pipeline & bảo vệ nội dung

### PDF preview (public / chưa mua)

- **Trang 1:** hiển thị đầy đủ (nếu bài chỉ 1 trang thì áp dụng tương ứng).
- **Các trang sau:** blur + watermark **tĩnh** (ví dụ `PREVIEW ONLY`).
- **Không** personalized watermark ở MVP (dynamic render + cache phức tạp).

### Audio preview

- **Thời lượng / đoạn preview do admin cấu hình theo từng bài** — không random đoạn (ổn định UX, đơn giản media/cache).

### PDF đã mua (download)

- **Watermark nhẹ theo user/email** — “DRM-lite” / deterrence; **không** coi là chống leak tuyệt đối.

### Xử lý sau upload

- **Async:** upload không block admin — lưu file gốc → queue xử lý → sinh preview.
- **MVP:** **Spring Async** đủ dùng (không bắt buộc message broker ngay từ đầu).

### Lưu trữ (định hướng)

- File gốc **private**; preview / thumbnail **public CDN** khi phù hợp; full audio & PDF delivery qua **signed URL / token** + kiểm quyền server-side.

---

## 6. Entitlement & subscription (thiết kế lõi)

### Nguyên tắc

- **Không** hard-code rule rải rác trong code UI.
- **Không** gắn entitlement trực tiếp theo `mediaType` — dùng **resource scope + permission** để mở rộng sau.

### Luồng khái niệm

```
User → Subscription / Purchase → Entitlement → Media Access
```

### Ví dụ entitlement (minh họa)

- `FULL_AUDIO_ALL_CATALOG` (Pro active).
- `FULL_PDF_PRODUCT_123` (đã mua product 123).
- (Tương tự cho bundle: scope bundle / product con tùy model DB.)

### Pro hết hạn

- Quyền Pro: **active đến hết billing period** đã trả (chuẩn SaaS).

---

## 7. Authentication & JWT (MVP — production-minded)

### Token

- **Access token:** ngắn hạn — khuyến nghị **~15 phút**.
- **Refresh token:** dài — **7–30 ngày** (chốt cụ thể trong implementation).

### Nội dung JWT (identity only)

- JWT chỉ nên chứa tối thiểu: **`userId`**, **`role`**.
- **Role:** `ADMIN` | `CUSTOMER`.
- **Không** đưa toàn bộ subscription/entitlement vào JWT (stale, revoke khó, token phình).

### Subscription & authorization

- Subscription là **trạng thái nghiệp vụ động** — **không** “tin hoàn toàn” từ JWT cho quyền nghe / tải.
- **Luồng chuẩn** cho endpoint nhạy cảm (stream, download PDF, v.v.):

```
Validate JWT → Kiểm tra subscription / entitlement (Redis cache hoặc DB) → Allow / Deny
```

- **Redis:** cache trạng thái subscription (và có thể mở rộng cache entitlement) để giảm tải DB.

### Phân tách trách nhiệm

| Layer | Trách nhiệm |
|--------|-------------|
| **JWT** | Authentication (ai đang gọi API). |
| **Subscription / Entitlement** | Authorization nghiệp vụ (được làm gì với asset nào). |

---

## 8. Catalog & variant

- **Giá:** theo **variant** (arrangement / độ khó / giá trị khác nhau).
- **Media:** **gắn với variant**; có thể **inherit** từ product khi hợp lý.
- **Cấu trúc đề xuất:** `Product` → `ProductVariant` → `MediaAssets`.

### Product types (MVP)

- SHEET_MUSIC, AUDIO, … — **VIDEO**, **COURSE** (và BUNDLE nếu dùng): **chỉ placeholder enum/schema**, **không** build feature đầy đủ ở MVP.

---

## 9. Streaming & hạ tầng MVP

- **Full audio:** **HTTP Range Request** trên **MP3** — **không** HLS ở Phase 1 (đủ cho MVP, độ phức tạp thấp).
- **Không** expose URL file full static công khai — luôn qua layer có **authorization**.

---

## 10. Search & CMS (MVP)

### Search / filter (có trong MVP)

- Catalog là core — cần search/filter sớm.
- **Trường MVP:** instrument, genre, difficulty, key, tags.
- **Phase đầu:** PostgreSQL Full Text Search; **Elasticsearch** chỉ khi catalog / traffic lớn hơn.

### CMS lite (có trong MVP)

- Phục vụ **branding nghệ sĩ:** About, Blog/news, Landing sections, Hero banners.
- **Đa ngôn ngữ:** **Không** ở MVP (SEO + duplicate content + độ phức tạp CMS).

### Reviews

- Thuộc **Phase 2**; **moderation thủ công** (spam / fake).

---

## 11. Analytics & Phase sau

- **MVP:** tập trung bán được hàng + quyền truy cập đúng; analytics nâng cao theo Phase 2 trong roadmap tổng (top bán, doanh thu, lượt nghe, subscription stats, v.v.).

---

## 12. Công nghệ & kiến trúc tổng thể

### Kiến trúc ứng dụng

- **Modular Monolith** + DDD-lite + Clean Architecture (Java).
- **Không** microservice ở MVP.

### Stack đề xuất

| Layer | Công nghệ |
|--------|-----------|
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA, Hibernate, Maven |
| Frontend | Next.js, React, TypeScript, TailwindCSS |
| DB | PostgreSQL |
| Cache | Redis (subscription cache, metadata hot, v.v.) |
| Object storage | S3-compatible / cloud storage + CDN |

### PDF processing (backend)

- Apache PDFBox / OpenPDF + ImageIO — convert trang, watermark, sinh preview.

---

## 13. Tổ chức repository

### Quyết định: **hai repository độc lập**

| Repo | Nội dung |
|------|----------|
| `scoreverse-backend` | Spring Boot |
| `scoreverse-frontend` | Next.js |

**Lý do:** lifecycle, deploy, CI tách nhau; đơn giản cho team nhỏ; versioning rõ.

**Monorepo** chỉ cân nhắc khi có mobile app, admin portal riêng, shared UI/SDK, hoặc nhiều team — **chưa** áp dụng lúc này.

> **Ghi chú workspace:** Thư mục cũ `SSM-SpringBoot` / `SSM-React` (nếu còn) nên được thay bằng hoặc migrate sang tên repo ở trên khi khởi tạo Git remote thực tế.

---

## 14. Phase 1 — phạm vi feature (checklist tóm tắt)

- [ ] Authentication (access + refresh, role ADMIN / CUSTOMER).
- [ ] Product catalog + variants + media; search/filter.
- [ ] PDF preview pipeline + audio preview; async processing.
- [ ] Cart, checkout, **VNPay**, order, trạng thái đơn.
- [ ] Download PDF đã mua (watermark nhẹ theo user).
- [ ] Pro subscription (monthly/yearly); full catalog audio stream với kiểm quyền server-side + Redis.
- [ ] Entitlement model (scope + permission).
- [ ] Wishlist.
- [ ] CMS lite (about, blog, landing).
- [ ] Security: signed URL / stream authorization, rate limiting (theo khả năng triển khai).

**Không** MVP: guest checkout, trial Pro, đa gateway, HLS, personalized preview watermark, đa ngôn ngữ CMS, video/course đầy đủ, reviews.

---

## 15. Tài liệu liên quan trong repo

- **Mục lục docs:** [`docs/README.md`](./README.md).
- Phân tích chi tiết ban đầu (Word): `docs/WEBSITE BÁN NHẠC.docx` (nếu có trong project).
- Bản text đã trích: `docs/extracted_text.txt` (sinh từ docx, có thể dùng để diff nhanh).
- **Thứ tự thiết kế triển khai trước khi code:** [`docs/IMPLEMENTATION-DESIGN-ROADMAP.md`](./IMPLEMENTATION-DESIGN-ROADMAP.md).
- **Thiết kế triển khai (Draft v1):** [`ERD-DESIGN.md`](./ERD-DESIGN.md), [`DOMAIN-MODEL.md`](./DOMAIN-MODEL.md), [`MODULE-DESIGN.md`](./MODULE-DESIGN.md), [`API-CONTRACT.md`](./API-CONTRACT.md), [`SEQUENCE-FLOWS.md`](./SEQUENCE-FLOWS.md), [`PERMISSION-MATRIX.md`](./PERMISSION-MATRIX.md), [`STATE-MACHINES.md`](./STATE-MACHINES.md), [`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md), [`DEPLOYMENT-ARCHITECTURE.md`](./DEPLOYMENT-ARCHITECTURE.md), [`CODING-CONVENTIONS.md`](./CODING-CONVENTIONS.md).
- **Sau design (foundation & delivery):** [`IMPLEMENTATION-DELIVERY-PHASE.md`](./IMPLEMENTATION-DELIVERY-PHASE.md).
- **Sau Foundation (core code theo slice):** [`CORE-IMPLEMENTATION-PHASE.md`](./CORE-IMPLEMENTATION-PHASE.md).

---

*Tài liệu được tổng hợp từ phân tích dự án và các phiên chốt requirement; cập nhật lần đầu: 2026-05-19. Bổ sung liên kết bộ design: 2026-05-19.*
