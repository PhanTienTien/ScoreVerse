# Deploy ScoreVerse (free tier): Render + Vercel + Aiven

Mục tiêu: dựng bản deploy để **test luồng end-to-end**, không phải production
thật. Xem các quyết định đã chốt ở cuối file trước khi bắt đầu.

## 0. Thứ tự khuyến nghị

Aiven (DB) → Render (backend) → Vercel (frontend) → quay lại Render cập nhật
`CORS_ALLOWED_ORIGINS` với domain Vercel thật.

---

## 1. Aiven — PostgreSQL

1. Tạo service **PostgreSQL** mới trên [console.aiven.io](https://console.aiven.io)
   (chọn plan miễn phí/dùng thử — Aiven hiện cấp credit dùng thử thay vì free
   plan vĩnh viễn cho hầu hết dịch vụ, kiểm tra lại khi tạo).
2. Sau khi service `RUNNING`, vào tab **Overview**, lấy **Connection
   Information**: Host, Port, Database name, User, Password.
3. Aiven bắt buộc SSL. Ghép thành JDBC URL dạng:
   ```
   jdbc:postgresql://<host>:<port>/<dbname>?sslmode=require
   ```
4. Không cần chạy migration thủ công — Flyway tự áp dụng 12 migration khi
   backend khởi động lần đầu.

## 2. Render — Backend (Spring Boot, Docker)

Repo đã có sẵn `scoreVerse-backend/Dockerfile` và `render.yaml` ở gốc repo.

**Cách 1 — Blueprint (khuyến nghị):**
1. Trên Render dashboard → **New** → **Blueprint** → chọn repo GitHub này.
   Render đọc `render.yaml` và tạo sẵn service `scoreverse-backend`.
2. Điền các biến đánh dấu `sync: false` trong tab Environment (xem
   `scoreVerse-backend/.env.example` để biết giá trị mẫu):
   - `SPRING_DATASOURCE_URL`, `DB_USER`, `DB_PASSWORD` — từ Aiven (bước 1)
   - `ADMIN_EMAIL`, `ADMIN_PASSWORD` — tài khoản admin sẽ được tự tạo khi
     backend khởi động lần đầu (xem `DataInitializer`)
   - `CORS_ALLOWED_ORIGINS` — để tạm `http://localhost:3000`, quay lại sửa
     sau khi có domain Vercel ở bước 3
   - `MEDIA_PUBLIC_BASE_URL` — URL Render cấp cho service này
     (dạng `https://scoreverse-backend-xxxx.onrender.com`), biết được sau
     lần deploy đầu tiên
   - `VNPAY_*` — bỏ trống nếu vẫn dùng mock payment (xem mục Payments bên dưới)
   - `JWT_SECRET` — Render tự sinh (`generateValue: true`), không cần điền

**Cách 2 — Thủ công:** New → Web Service → Docker → root directory
`scoreVerse-backend` → copy toàn bộ biến trong `render.yaml`/`.env.example`
vào tab Environment.

3. Deploy. Theo dõi log — kỳ vọng thấy `Flyway ... Successfully applied 12
   migrations` rồi `Started ScoreverseApplication`.
4. Free tier: instance ngủ sau ~15 phút không có traffic, request đầu tiên
   sau đó sẽ chậm (cold start ~30-60s) — bình thường, không phải lỗi.

## 3. Vercel — Frontend (Next.js)

1. New Project → import repo → **Root Directory**: `scoreVerse-frontend`
   (Vercel tự nhận diện Next.js, không cần cấu hình build command).
2. Project Settings → Environment Variables → thêm:
   ```
   NEXT_PUBLIC_API_BASE_URL = https://<backend-url-từ-bước-2>.onrender.com
   ```
3. Deploy. Lấy domain Vercel cấp (vd `https://scoreverse.vercel.app`).
4. Quay lại Render, cập nhật `CORS_ALLOWED_ORIGINS` = domain Vercel vừa lấy
   (không có dấu `/` cuối), lưu → Render tự redeploy.

## 3b. Thanh toán thật không cần hợp đồng bên thứ 3 (VietQR)

Khi `VNPAY_TMN_CODE` để trống và `BANK_TRANSFER_ACCOUNT_NO` được điền
(`render.yaml`), checkout sẽ tự chuyển sang trang VietQR — khách quét mã,
số tiền + nội dung (mã đơn hàng) đã điền sẵn, chuyển thẳng vào tài khoản cá
nhân bạn cấu hình. **Không có xác nhận tự động** ở bước này (chưa nối
Casso/SePay) — sau khi khách chuyển khoản, vào Admin → Đơn hàng → tra cứu
đơn đang `PENDING`, đối chiếu đúng số tiền/mã đơn trên app ngân hàng, bấm
**"Xác nhận đã thanh toán"** để cấp quyền truy cập cho khách ngay.

Muốn bước xác nhận diễn ra tự động (không phải tự bấm tay mỗi đơn), nối
thêm **Casso**:
1. Đăng ký tài khoản tại casso.vn, kết nối tài khoản MBBank (`0389129578`).
2. Vào **Webhooks** trên dashboard Casso → thêm URL
   `https://<backend>.onrender.com/api/v1/payments/bank-transfer/webhook`,
   tạo **Secure Token**.
3. Điền token đó vào `CASSO_SECURE_TOKEN` trên Render.

Không có Casso, hệ thống vẫn hoạt động bình thường — chỉ khác là phải tự
bấm nút admin xác nhận thay vì tự động. Nút admin **luôn hoạt động** dù có
nối Casso hay không — dùng làm lưới an toàn khi webhook lỡ không bắn (Casso
lỗi, ngân hàng báo chậm, nội dung CK bị sai...).

**Lưu ý payload Casso**: code hiện xử lý theo cấu trúc payload phổ biến của
Casso (`description`/`amount` trong mảng `data`), nhưng chưa được kiểm
chứng trực tiếp với tài khoản Casso thật. Nếu sau khi nối xong mà đơn không
tự chuyển `PAID`, xem log Render tìm dòng `WARN` (`Casso webhook: no order
number found...` hoặc `no payment found...`) — thường chỉ cần đổi lại tên
field trong `CassoWebhookPayload.java` cho khớp payload thật.

## 4. Upstash (Redis) — không cần

Codebase hiện **chưa sử dụng Redis ở đâu cả** — `docker-compose.yml` chỉ
provision sẵn cho tương lai (memory ghi "nice-to-have: Redis cache
subscription", chưa triển khai). Bỏ qua Upstash cho tới khi thực sự thêm
tính năng cần cache/session phân tán.

## 5. Kiểm thử sau khi deploy

Lặp lại đúng bộ luồng đã test local (auth, catalog, cart, checkout,
subscription, media, admin dashboard...) nhắm vào domain Vercel. Nếu cần
test thanh toán mock: đặt `DEV_PAYMENT_ENABLED=true` trên Render, test xong
**nhớ đặt lại `false`**.

---

## Các quyết định đã chốt

- **Media storage**: giữ local disk trên Render (ephemeral). File PDF/audio/
  ảnh preview **sẽ mất mỗi khi redeploy hoặc instance bị recycle** (free
  tier không có persistent disk). Cần test lại thì upload lại sản phẩm mẫu
  qua admin. Nếu sau này muốn giữ media lâu dài, cần thêm S3-compatible
  adapter (vd Cloudflare R2) — interface `ObjectStorage` đã có sẵn nhưng 3
  call site (`MediaService`, `MediaContentDelivery`, `MediaJobExecutor`)
  đang dùng `resolvePath()` kiểu filesystem nên cần sửa thêm, không phải
  việc nhỏ.
- **Dev-mode payment**: `DEV_PAYMENT_ENABLED` mặc định `false` trên Render
  (`render.yaml`), mặc định `true` khi chạy local (không đổi hành vi cũ).
  Bật tạm trên Render khi cần test checkout, tắt lại sau.
