# ScoreVerse — Tài liệu thiết kế (docs)

Thứ tự đọc / thực hiện gợi ý:

| Thứ tự | Tài liệu | Mô tả |
|--------|----------|--------|
| 1 | [MVP-SPEC.md](./MVP-SPEC.md) | Chốt nghiệp vụ & kiến trúc MVP (single source of truth). |
| 2 | [IMPLEMENTATION-DESIGN-ROADMAP.md](./IMPLEMENTATION-DESIGN-ROADMAP.md) | Trình tự: design trước, code sau. |
| 3 | [ERD-DESIGN.md](./ERD-DESIGN.md) | Quan hệ DB, entity, khóa, ghi chú migration. |
| 4 | [DOMAIN-MODEL.md](./DOMAIN-MODEL.md) | Bounded context, aggregate, invariant. |
| 5 | [MODULE-DESIGN.md](./MODULE-DESIGN.md) | Package backend, phụ thuộc giữa module. |
| 6 | [API-CONTRACT.md](./API-CONTRACT.md) | Contract REST v1 (path, body, lỗi, phân trang). |
| 7 | [PERMISSION-MATRIX.md](./PERMISSION-MATRIX.md) | Ma trận quyền / entitlement theo actor. |
| 8 | [STATE-MACHINES.md](./STATE-MACHINES.md) | Order, payment, subscription, job xử lý media. |
| 9 | [SEQUENCE-FLOWS.md](./SEQUENCE-FLOWS.md) | Luồng sequence (Mermaid). |
| 10 | [SECURITY-DESIGN.md](./SECURITY-DESIGN.md) | JWT, refresh, signed URL, VNPay, rate limit. |
| 11 | [DEPLOYMENT-ARCHITECTURE.md](./DEPLOYMENT-ARCHITECTURE.md) | Môi trường triển khai MVP. |
| 12 | [CODING-CONVENTIONS.md](./CODING-CONVENTIONS.md) | Quy ước Java / TypeScript. |

### Sau khi design đã đủ & được review

| Thứ tự | Tài liệu | Mô tả |
|--------|----------|--------|
| 13 | [IMPLEMENTATION-DELIVERY-PHASE.md](./IMPLEMENTATION-DELIVERY-PHASE.md) | **Implementation & Delivery:** foundation → integration → test → deploy. |
| 14 | [CORE-IMPLEMENTATION-PHASE.md](./CORE-IMPLEMENTATION-PHASE.md) | **Sau Foundation:** migrations, auth, catalog, media, commerce, subscription — vertical slices Phase A–G. |
| — | [../scoreverse-backend/README.md](../scoreverse-backend/README.md) | **Code Phase A:** Flyway V1–V5 + JPA entities (đã scaffold). |

**Nguồn gốc phân tích gốc:** `WEBSITE BÁN NHẠC.docx`, `extracted_text.txt` (nếu có trong thư mục).

---

*Bản mục lục: 2026-05-19. Các file design là bản nháp v1 — sửa khi review. Bổ sung delivery phase: 2026-05-19.*
