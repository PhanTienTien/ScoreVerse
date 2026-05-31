# ScoreVerse — Coding Conventions (Draft v1)

Quy ước cho **`scoreverse-backend`** (Java 21 + Spring Boot) và **`scoreverse-frontend`** (Next.js + TypeScript). Có thể thay bằng file tooling riêng (`.editorconfig`, Checkstyle, ESLint) khi repo code được tạo.

---

## 1. Chung

- **Ngôn ngữ tài liệu code:** JavaDoc / JSDoc tiếng Anh ngắn gọn cho public API; comment giải thích **tại sao**, không lặp **cái gì**.
- **Tên:** rõ nghĩa domain (`Entitlement`, `Variant`), tránh `Manager`, `Helper` mơ hồ.
- **Định dạng:** 4 spaces (Java), 2 spaces (TS) — hoặc thống nhất Prettier cho cả FE.

---

## 2. Java / Spring Boot

### 2.1 Kiến trúc lớp (Clean-ish)

- `api` — controller mỏng; không business logic dày.
- `application` — use case, transaction boundary `@Transactional`.
- `domain` — entity, value object; hạn chế phụ thuộc framework.
- `infrastructure` — JPA repository implementation, client VNPay, S3.

### 2.2 Quy ước REST

- Danh từ số nhiều cho resource: `/products`, `/orders`.
- Dùng `ResponseEntity` hoặc wrapper thống nhất lỗi (RFC 7807).

### 2.3 Validation

- `jakarta.validation` trên DTO request; không trust client.

### 2.4 MapStruct (tùy)

- Map entity ↔ DTO nếu đủ phức tạp; tránh mapper thủ công dài.

### 2.5 Test

- **JUnit 5** + **Testcontainers** cho integration DB (khi repo sẵn sàng).
- Đặt tên: `MethodName_condition_expected`.

---

## 3. TypeScript / Next.js

### 3.1 Module & import

- Alias `@/` cho `src/` (nếu dùng).
- Ưu tiên **named export** cho components/util.

### 3.2 Data fetching

- Server Components / `fetch` với cache policy rõ; client state (cart) có thể dùng Zustand/React Query — **chốt một** để tránh chồng chéo.

### 3.3 API client

- Gói `fetch` trong `lib/api-client.ts` — base URL, attach Bearer, xử lý 401 → refresh flow.

### 3.4 Env

- `NEXT_PUBLIC_*` chỉ cho dữ liệu không nhạy cảm; không đặt secret payment ở public env.

### 3.5 Lint & format

- ESLint + Prettier; `strict: true` trong `tsconfig.json`.

---

## 4. Git & PR (khi đã có remote)

- Branch: `feature/`, `fix/`, `docs/`.
- PR nhỏ, mô tả **mục đích** + ảnh hưởng migration.

---

## 5. Versioning API

- Path `/api/v1`; breaking change → `v2` song song thời gian ngắn nếu cần.

---

*Bản nháp v1 — 2026-05-19.*
