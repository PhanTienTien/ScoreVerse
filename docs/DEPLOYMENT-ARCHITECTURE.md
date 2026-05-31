# ScoreVerse — Deployment Architecture (MVP, Draft v1)

Mô tả **kiến trúc triển khai tham chiếu** cho MVP; có thể đơn giản hóa khi dev local (Docker Compose).

---

## 1. Thành phần runtime

```mermaid
flowchart LR
  subgraph clients
    U[Browser users]
    A[Admin]
  end
  subgraph edge
    CDN[CDN static previews]
  end
  subgraph fe
    NEXT[Next.js frontend]
  end
  subgraph be
    API[Spring Boot API]
  end
  subgraph data
    PG[(PostgreSQL)]
    RD[(Redis)]
    S3[(Object storage S3-compatible)]
  end
  subgraph pay
    VN[VNPay]
  end

  U --> NEXT
  A --> NEXT
  NEXT --> API
  API --> PG
  API --> RD
  API --> S3
  NEXT --> CDN
  CDN --> S3
  API --> VN
  U --> VN
```

- **Frontend:** Vercel / VM / container — tách deploy với backend.
- **Backend:** 1+ instance JVM (scale horizontal sau).
- **PostgreSQL:** managed RDS tương đương hoặc VM.
- **Redis:** managed cache.
- **Object storage + CDN:** preview/thumbnail; audio/PDF gốc private.

---

## 2. Môi trường

| Môi trường | Mục đích |
|------------|----------|
| `local` | Docker Compose: Postgres + Redis + MinIO; mock VNPay sandbox |
| `staging` | Giống prod thu nhỏ; sandbox VNPay |
| `production` | TLS end-to-end; secret rotation |

---

## 3. Biến môi trường (gợi ý)

| Biến | Ý nghĩa |
|------|---------|
| `DATABASE_URL` / `SPRING_DATASOURCE_*` | Kết nối PostgreSQL |
| `REDIS_URL` | Cache subscription |
| `S3_ENDPOINT`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY` | Storage |
| `JWT_ISSUER`, `JWT_PRIVATE_KEY` / `JWT_SECRET` | Ký token |
| `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET`, `VNPAY_RETURN_URL`, `VNPAY_IPN_URL` | Thanh toán |
| `CORS_ALLOWED_ORIGINS` | Frontend origin |

---

## 4. CI/CD (gợi ý)

- **Backend:** build Maven → test → image Docker → deploy (GitHub Actions / GitLab CI).
- **Frontend:** `pnpm build` / `npm run build` → deploy static/SSR host.
- **DB migration:** Flyway/Liquibase chạy trước hoặc trong startup (chốt chiến lược zero-downtime sau).

---

## 5. Observability MVP

- **Logs:** JSON structured (requestId, userId).
- **Metrics:** JVM + HTTP (Micrometer) — tùy budget.
- **Health:** `/actuator/health` (bảo vệ không public lộ nhạy cảm).

---

## 6. Sao lưu & DR (tối thiểu)

- Postgres automated backup hàng ngày.
- Object storage versioning (tùy nhà cung cấp) cho file gốc quan trọng.

---

*Bản nháp v1 — 2026-05-19.*
