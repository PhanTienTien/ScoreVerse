# ScoreVerse — Sequence & Business Flows (Draft v1)

Bám [`MVP-SPEC.md`](./MVP-SPEC.md), [`API-CONTRACT.md`](./API-CONTRACT.md), [`SECURITY-DESIGN.md`](./SECURITY-DESIGN.md). Diagram dùng [Mermaid](https://mermaid.js.org/) (render trên GitHub / VS Code).

---

## 1. Đăng nhập & làm mới token

```mermaid
sequenceDiagram
  participant C as Client
  participant A as Auth API
  participant D as DB

  C->>A: POST /auth/login
  A->>D: verify user + password
  D-->>A: user + role
  A->>D: store refresh token hash
  A-->>C: accessToken + refreshToken

  C->>A: POST /auth/refresh
  A->>D: validate refresh hash + not revoked
  A-->>C: new accessToken (optional rotate refresh)
```

---

## 2. Checkout one-time (VNPay redirect)

```mermaid
sequenceDiagram
  participant C as Client
  participant Co as Commerce API
  participant D as DB
  participant V as VNPay

  C->>Co: POST /checkout (Bearer)
  Co->>D: validate cart, load prices
  Co->>D: create Order PENDING + Payment PENDING
  Co->>V: build payment URL + signature
  Co-->>C: orderId + vnpayPaymentUrl
  C->>V: redirect user browser
  V-->>C: redirect return URL to backend / frontend
```

---

## 3. VNPay IPN (server-to-server) — grant entitlement

```mermaid
sequenceDiagram
  participant V as VNPay
  participant P as PaymentController
  participant D as DB
  participant E as EntitlementService

  V->>P: POST /payments/vnpay/ipn
  P->>P: verify signature + amount + txn ref
  P->>D: SELECT payment by gateway_txn_ref (idempotent)
  alt already processed
    P-->>V: 200 OK (ack, no-op)
  else success first time
    P->>D: update Payment SUCCESS, Order PAID
    P->>E: grant entitlements from order lines
    E->>D: insert entitlements
    P-->>V: 200 OK
  end
```

**Refund (MVP nếu có):** luồng tương tự admin → `Order REFUNDED` → `E.revoke` theo `source_id = orderId`.

---

## 4. Full audio stream (Range MP3)

```mermaid
sequenceDiagram
  participant C as Client
  participant M as Media API
  participant R as Redis
  participant D as DB
  participant S as Object Storage

  C->>M: GET /media/{assetId}/stream (Bearer, Range?)
  M->>M: validate JWT → userId, role
  M->>R: get subscription snapshot (optional cache)
  M->>D: resolve variant + product + entitlements
  M->>M: AccessDecisionService
  alt allowed
    M->>S: fetch or presigned stream
    M-->>C: 206 Partial Content / 200 + audio/mpeg
  else denied
    M-->>C: 403 ENTITLEMENT_DENIED
  end
```

---

## 5. Download PDF đã mua (watermark nhẹ)

```mermaid
sequenceDiagram
  participant C as Client
  participant M as Media API
  participant D as DB
  participant J as Async job / worker

  C->>M: GET /media/{assetId}/download
  M->>M: JWT + entitlement FULL_PDF
  alt sync watermark MVP
    M->>M: apply watermark(user email) stream
    M-->>C: application/pdf attachment
  else async generate once
    M->>J: enqueue personalized file
    M-->>C: 202 + poll URL (chỉ nếu chọn design async)
  end
```

**MVP khuyến nghị:** stream PDF đã watermark on-the-fly hoặc cache theo `(userId, assetId)` — chốt khi implement để tránh disk blow-up.

---

## 6. Đăng ký Pro & thanh toán kỳ đầu

```mermaid
sequenceDiagram
  participant C as Client
  participant S as Subscription API
  participant D as DB
  participant V as VNPay

  C->>S: POST /subscription/checkout { planCode }
  S->>D: create Subscription PENDING_PAYMENT (or reuse order model)
  S->>V: payment URL
  S-->>C: vnpayPaymentUrl
  Note over V,S: IPN tương tự mục 3 → activate subscription + grant FULL_AUDIO_CATALOG
```

*(Renewal billing — bổ sung sequence khi chốt model thanh toán định kỳ VNPay.)*

---

## 7. Hủy subscription (cancel at period end)

```mermaid
sequenceDiagram
  participant C as Client
  participant S as Subscription API
  participant D as DB

  C->>S: POST /subscription/cancel
  S->>D: set cancel_at_period_end = true
  S-->>C: current_period_end unchanged, still Pro until then
```

---

## 8. Admin upload PDF → pipeline preview

```mermaid
sequenceDiagram
  participant A as Admin Client
  participant M as Media API
  participant D as DB
  participant Q as @Async worker

  A->>M: upload original PDF / presigned complete
  M->>D: insert media_asset PDF_ORIGINAL, status PENDING
  M->>Q: enqueue PDF_PREVIEW job
  Q->>Q: PDFBox render pages 1..n
  Q->>D: insert preview assets + update READY
```

---

## 9. Guest xem catalog preview

```mermaid
sequenceDiagram
  participant G as Guest
  participant Cat as Catalog API
  participant Med as Media CDN

  G->>Cat: GET /products/{slug} (no auth)
  Cat-->>G: preview URLs (public)
  G->>Med: GET static preview image / short audio clip
```

---

*Bản nháp v1 — 2026-05-19.*
