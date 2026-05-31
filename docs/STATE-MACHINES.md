# ScoreVerse — State Machines (Draft v1)

Mô tả **trạng thái** và **chuyển hợp lệ** cho Order, Payment, Subscription, Media processing. Bám [`MVP-SPEC.md`](./MVP-SPEC.md).

---

## 1. Order (đơn hàng digital)

```mermaid
stateDiagram-v2
  [*] --> PENDING: checkout created
  PENDING --> PAID: payment success (IPN)
  PENDING --> CANCELLED: user cancel / timeout policy
  PAID --> REFUNDED: admin refund
  PAID --> [*]: terminal success
  REFUNDED --> [*]: entitlements revoked
  CANCELLED --> [*]
  FAILED --> [*]: payment failed final
```

| Trạng thái | Ý nghĩa |
|------------|---------|
| `PENDING` | Đã tạo order, chờ thanh toán |
| `PAID` | Đã thanh toán, entitlement đã / đang grant |
| `FAILED` | Thanh toán thất bại không recover (ít dùng nếu gộp vào CANCELLED) |
| `CANCELLED` | Hủy trước khi trả tiền |
| `REFUNDED` | Đã hoàn tiền — thu hồi quyền |

**Ghi chú:** Có thể gộp `FAILED` vào `CANCELLED` để giảm enum — chốt trong migration.

---

## 2. Payment (VNPay)

```mermaid
stateDiagram-v2
  [*] --> PENDING: checkout
  PENDING --> SUCCESS: IPN verified success
  PENDING --> FAILED: IPN failed / declined
  SUCCESS --> REFUNDED: refund processed
  SUCCESS --> [*]
  FAILED --> [*]
  REFUNDED --> [*]
```

**Invariant:** `SUCCESS` chỉ một lần cho mỗi `gateway_txn_ref` (unique).

---

## 3. Subscription (Pro)

```mermaid
stateDiagram-v2
  [*] --> PENDING_PAYMENT: user starts checkout
  PENDING_PAYMENT --> ACTIVE: first payment success
  PENDING_PAYMENT --> EXPIRED: abandoned / never paid
  ACTIVE --> ACTIVE: renew success extends period
  ACTIVE --> CANCELLED: cancel_at_period_end set true
  CANCELLED --> EXPIRED: current_period_end reached
  ACTIVE --> EXPIRED: no renew after period end
  EXPIRED --> ACTIVE: user resubscribe + pay
```

| Trạng thái | Quyền catalog audio |
|------------|----------------------|
| `ACTIVE` trong kỳ | ✅ `FULL_AUDIO_CATALOG` |
| `CANCELLED` (vẫn trong kỳ) | ✅ đến hết kỳ |
| `EXPIRED` / chưa từng paid | ❌ |

---

## 4. Entitlement (dòng quyền)

Không phải state machine phức tạp; tối thiểu:

```mermaid
stateDiagram-v2
  [*] --> ACTIVE: granted
  ACTIVE --> REVOKED: refund / admin revoke
  REVOKED --> [*]
```

- **Purchase:** `ACTIVE`, `valid_until = null` (vĩnh viễn) trừ khi refund.
- **Subscription-scoped:** có thể lưu `valid_until` theo kỳ **hoặc** derive từ subscription — tránh duplicate nguồn sự thật: **khuyến nghị** entitlement catalog mirror `current_period_end` khi grant/renew và cập nhật khi renew.

---

## 5. Media processing job

```mermaid
stateDiagram-v2
  [*] --> QUEUED: upload registered
  QUEUED --> RUNNING: worker picked
  RUNNING --> DONE: previews written
  RUNNING --> FAILED: exception
  FAILED --> QUEUED: manual retry admin
  DONE --> [*]
```

---

## 6. Product publication (catalog)

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> PUBLISHED: admin publish rules pass
  PUBLISHED --> DRAFT: unpublish
  PUBLISHED --> ARCHIVED: retire
  ARCHIVED --> [*]
```

**Invariant publish:** đủ media tối thiểu + giá variant > 0 (nếu business yêu cầu).

---

*Bản nháp v1 — 2026-05-19.*
