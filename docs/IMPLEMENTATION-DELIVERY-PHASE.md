# ScoreVerse — Implementation & Delivery Phase

Tài liệu này mô tả **giai đoạn sau khi bộ thiết kế đã đủ** (ERD, domain model, API contract, security, module design, sequence, permission matrix). Đây là lúc **engineering execution** bắt đầu theo hướng **platform**, không phải “design xong rồi nhảy vào CRUD controller”.

**Điều kiện vào giai đoạn này:** các tài liệu trong [`README.md`](./README.md) (mục design) đã được **review & chốt** ở mức triển khai; các mục “chốt khi implement” trong [`ERD-DESIGN.md`](./ERD-DESIGN.md) / [`API-CONTRACT.md`](./API-CONTRACT.md) đã có quyết định.

---

## 1. Hai giai đoạn tâm lý khác nhau

| Giai đoạn | Nội dung |
|-----------|----------|
| **Trước** | Requirement, architecture, **detailed design** (đã có trong `docs/`). |
| **Sau** | **Implementation & Delivery** — foundation, infrastructure, feature theo module, integration, test, deploy, observability. |

```text
Implementation & Delivery Phase
    → engineering execution thật sự
```

---

## 2. Flow tổng thể (Enterprise)

```text
Requirement
    ↓
Architecture
    ↓
Detailed Design
    ↓
Foundation Setup          ← bắt đầu tại đây sau khi design đủ
    ↓
Core Infrastructure & Core Domain   ← chi tiết: CORE-IMPLEMENTATION-PHASE.md
    ↓
Feature slices (commerce, subscription, CMS) + Integration
    ↓
Integration
    ↓
Testing
    ↓
Deployment
    ↓
Observability (tiếp tục cải thiện)
```

---

## 3. Foundation Setup (KHÔNG code feature ngay)

### 3.1 Backend (`scoreverse-backend`)

- Tạo project **Spring Boot** (Java 21), Maven.
- **Package/module** theo [`MODULE-DESIGN.md`](./MODULE-DESIGN.md).
- Dependencies: Web, Security, Data JPA, Validation, Redis, Flyway, Actuator, v.v. (chốt theo need).
- **Cấu hình môi trường:** `application-*.yml`, không hardcode secret.
- **Docker:** Dockerfile + (khuyến nghị) Compose local: PostgreSQL, Redis, MinIO.
- **DB evolution:** **Flyway** (hoặc Liquibase) — **không** tạo bảng thủ công rời rạc trên prod.

Ví dụ versioning migration:

```text
V1__init_schema.sql
V2__catalog_tables.sql
V3__commerce_tables.sql
V4__subscription_entitlement.sql
```

Đây là **production-grade DB evolution**.

### 3.2 Frontend (`scoreverse-frontend`)

- Tạo **Next.js** (App Router), TypeScript, Tailwind.
- **Routing** + layout (marketing, shop, account, admin nếu tách route).
- **Auth foundation:** client/server phù hợp với refresh (cookie vs body — theo [`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md)).
- **API client** chung (base URL, Bearer, 401 → refresh).
- ESLint + Prettier, alias `@/`.

### 3.3 Coding conventions & API hợp đồng

Chốt và ghi cụ thể (bổ sung [`CODING-CONVENTIONS.md`](./CODING-CONVENTIONS.md) khi repo code tồn tại):

| Category | Ví dụ / ghi chú |
|----------|------------------|
| Naming | `ProductService`, `OrderRepository` |
| Package | Feature/module-based (`com.scoreverse.catalog...`) |
| DTO | `CreateProductRequest`, `ProductResponse` |
| Exception | `GlobalExceptionHandler` + mã lỗi thống nhất [`API-CONTRACT.md`](./API-CONTRACT.md) |
| Response | `ApiResponse<T>` hoặc RFC 7807 — **một** chuẩn toàn hệ |
| Logging | SLF4J + structured fields (requestId, userId) |
| Mapping | MapStruct hoặc manual có quy tắc rõ |

### 3.4 CI/CD (foundation)

- Pipeline: build, test, lint (backend + frontend tách job theo repo).
- Artifact: Docker image backend; static/SSR deploy frontend.

---

## 4. Core Infrastructure & Core Domain (sau Foundation)

**Chi tiết đầy đủ (Phase A→G, vertical slices, checklist):** [`CORE-IMPLEMENTATION-PHASE.md`](./CORE-IMPLEMENTATION-PHASE.md).

Tóm tắt:

- **Phase A:** Flyway migrations + core entities (users, catalog, media metadata).
- **Phase B:** Identity & Security (JWT, refresh, `/me`).
- **Phase C:** Catalog (product, variant, tags, search).
- **Phase D:** Media (upload, preview pipeline, stream skeleton).
- **Phase E:** Commerce + VNPay (cart, checkout, IPN → entitlement).
- **Phase F:** Subscription + entitlement + `AccessDecisionService`.
- **Phase G:** CMS + polish.

Infrastructure wiring (Postgres pool, Redis, S3 client, security filter) được **hoàn thiện dần** trong các phase trên, không tách một “infra sprint” vô hạn trước khi có migration + auth.

---

## 5. Feature implementation — thứ tự (tham chiếu)

Trùng với Phase B–G trong [`CORE-IMPLEMENTATION-PHASE.md`](./CORE-IMPLEMENTATION-PHASE.md). Module: [`MODULE-DESIGN.md`](./MODULE-DESIGN.md). Contract: [`API-CONTRACT.md`](./API-CONTRACT.md).

---

## 6. Integration phase

Ví dụ end-to-end cần verify:

```text
VNPay webhook / return
    → Order success
    → Entitlement created
    → Audio / PDF access đúng policy
```

Luồng chi tiết: [`SEQUENCE-FLOWS.md`](./SEQUENCE-FLOWS.md).

---

## 7. Testing

| Loại | Trọng tâm |
|------|-----------|
| **Unit** | Entitlement rules, access validation, pricing/totals order, state transitions |
| **Integration** | Auth, payment IPN idempotent, stream với Range + entitlement |
| **Manual / UAT** | Customer journey, admin upload → preview ready, Pro subscribe |

---

## 8. Deployment

- **Backend:** Docker, có thể Nginx reverse proxy, VPS / managed container.
- **Frontend:** Vercel **hoặc** Docker + VPS (chốt một).
- **Storage:** S3-compatible + CDN cho preview — [`DEPLOYMENT-ARCHITECTURE.md`](./DEPLOYMENT-ARCHITECTURE.md).

---

## 9. Observability

- Logging có cấu trúc; health check; sau đó metrics, error tracking (Sentry tương đương), analytics nghiệp vụ theo roadmap.

---

## 10. Điểm then chốt (tư duy)

Enterprise development **không phải:** design xong → viết controller CRUD.

**Mà là:** **build system foundation** (project, infra, convention, security, migration) **rồi mới** feature theo module.

Bạn đang build **platform architecture**, không phải bài tập CRUD.

---

## 11. Thứ tự “đúng nhất” tóm tắt

```text
Hiện tại:     Requirement & Architecture (+ Detailed Design trong docs)
Tiếp theo:    Review / chốt các điểm mở trong ERD & API
Sau đó:       Foundation Setup
Sau đó:       Core Infrastructure + Security foundation + Flyway
Sau đó:       Feature-by-feature theo thứ tự mục 5
Sau đó:       Integration → Testing → Deployment → Observability
```

---

## 12. Liên kết tài liệu

| Tài liệu | Vai trò |
|----------|---------|
| [`MVP-SPEC.md`](./MVP-SPEC.md) | Chân lý nghiệp vụ MVP |
| [`IMPLEMENTATION-DESIGN-ROADMAP.md`](./IMPLEMENTATION-DESIGN-ROADMAP.md) | Design trước, code sau |
| [`README.md`](./README.md) | Mục lục toàn bộ design |
| **File này** | Sau design đủ → foundation & delivery |
| [`CORE-IMPLEMENTATION-PHASE.md`](./CORE-IMPLEMENTATION-PHASE.md) | Sau Foundation → migrations, auth, catalog, media, commerce, subscription (vertical slices) |

---

*Bản nháp v1 — 2026-05-19.*
