"use client";

import { Suspense, useState } from "react";
import { useSearchParams } from "next/navigation";
import { ShieldCheck, CreditCard, X, AlertTriangle, Loader2 } from "lucide-react";
import { formatPrice } from "@/lib/utils";

const BASE = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://localhost:8080";

function MockPaymentContent() {
  const params     = useSearchParams();
  const txnRef     = params.get("txnRef") ?? "";
  const amount     = parseInt(params.get("amount") ?? "0", 10);
  const orderInfo  = params.get("orderInfo") ?? "";

  const [paying, setPaying]     = useState(false);
  const [cancelling, setCancelling] = useState(false);

  const handlePay = () => {
    setPaying(true);
    // Navigate to the dev-simulate endpoint — backend marks payment as paid
    // then 302-redirects the browser to /checkout/result?vnp_ResponseCode=00&...
    window.location.href = `${BASE}/api/v1/payments/vnpay/dev-simulate?txnRef=${encodeURIComponent(txnRef)}`;
  };

  const handleCancel = () => {
    setCancelling(true);
    window.location.href = `/checkout/result?vnp_ResponseCode=24&vnp_TxnRef=${encodeURIComponent(txnRef)}`;
  };

  return (
    <div className="min-h-screen bg-gray-50 flex items-center justify-center px-4">
      <div className="w-full max-w-md">

        {/* Dev mode banner */}
        <div className="mb-4 flex items-center gap-2 rounded-xl bg-amber-50 border border-amber-200 px-4 py-2.5 text-sm text-amber-700">
          <AlertTriangle className="h-4 w-4 shrink-0" />
          <span><strong>Môi trường phát triển</strong> — Không có tiền thật được chuyển</span>
        </div>

        <div className="bg-white rounded-2xl border border-gray-200 shadow-sm overflow-hidden">
          {/* Header */}
          <div className="bg-gradient-to-r from-brand-600 to-brand-500 px-6 py-5 flex items-center gap-3">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-white/20">
              <ShieldCheck className="h-5 w-5 text-white" />
            </div>
            <div>
              <p className="text-xs text-white/70 font-medium">Cổng thanh toán</p>
              <p className="text-lg font-bold text-white">ScoreVerse Pay (Dev)</p>
            </div>
          </div>

          {/* Order summary */}
          <div className="px-6 py-5 border-b border-gray-100 space-y-3">
            <h2 className="text-sm font-semibold text-gray-500 uppercase tracking-wide">Chi tiết đơn hàng</h2>
            <div className="flex justify-between text-sm">
              <span className="text-gray-500">Mã đơn hàng</span>
              <span className="font-mono font-medium text-gray-800">{txnRef}</span>
            </div>
            {orderInfo && (
              <div className="flex justify-between text-sm">
                <span className="text-gray-500">Sản phẩm</span>
                <span className="font-medium text-gray-800 text-right max-w-[200px]">{orderInfo}</span>
              </div>
            )}
            <div className="flex justify-between items-center pt-2 border-t border-gray-100">
              <span className="font-semibold text-gray-700">Tổng thanh toán</span>
              <span className="text-xl font-extrabold text-brand-700">{formatPrice(amount, "VND")}</span>
            </div>
          </div>

          {/* Payment method (visual only) */}
          <div className="px-6 py-4 border-b border-gray-100">
            <p className="text-xs font-semibold text-gray-500 uppercase tracking-wide mb-3">Phương thức thanh toán</p>
            <div className="flex items-center gap-3 rounded-xl border-2 border-brand-400 bg-brand-50 px-4 py-3">
              <CreditCard className="h-5 w-5 text-brand-600 shrink-0" />
              <div>
                <p className="text-sm font-semibold text-brand-800">Thẻ / Ví điện tử (Mô phỏng)</p>
                <p className="text-xs text-brand-600">Nhấn "Thanh toán" để xác nhận</p>
              </div>
            </div>
          </div>

          {/* Actions */}
          <div className="px-6 py-5 space-y-3">
            <button
              onClick={handlePay}
              disabled={paying || cancelling}
              className="btn-primary w-full py-3 text-base font-semibold gap-2"
            >
              {paying ? (
                <><Loader2 className="h-4 w-4 animate-spin" /> Đang xử lý...</>
              ) : (
                <><ShieldCheck className="h-4 w-4" /> Xác nhận thanh toán</>
              )}
            </button>
            <button
              onClick={handleCancel}
              disabled={paying || cancelling}
              className="btn-outline w-full py-2.5 text-sm gap-2 text-gray-600 hover:text-red-600 hover:border-red-300"
            >
              {cancelling ? (
                <><Loader2 className="h-4 w-4 animate-spin" /> Đang hủy...</>
              ) : (
                <><X className="h-4 w-4" /> Hủy giao dịch</>
              )}
            </button>
          </div>

          {/* Footer */}
          <div className="px-6 pb-4 text-center">
            <p className="text-xs text-gray-400">
              Giao dịch được mã hóa và bảo mật SSL · Mã: {txnRef}
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}

export default function MockPaymentPage() {
  return (
    <Suspense fallback={
      <div className="min-h-screen flex items-center justify-center">
        <Loader2 className="h-8 w-8 animate-spin text-brand-600" />
      </div>
    }>
      <MockPaymentContent />
    </Suspense>
  );
}
