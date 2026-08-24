"use client";

import { Suspense, useEffect } from "react";
import { useSearchParams } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { ShieldCheck, Landmark, Loader2 } from "lucide-react";
import { formatPrice } from "@/lib/utils";
import { commerceApi } from "@/lib/api-client";

function BankTransferContent() {
  const params      = useSearchParams();
  const orderId     = params.get("orderId") ?? "";
  const orderNumber = params.get("orderNumber") ?? "";
  const amount      = parseInt(params.get("amount") ?? "0", 10);
  const bankBin     = params.get("bankBin") ?? "";
  const accountNo   = params.get("accountNo") ?? "";
  const accountName = params.get("accountName") ?? "";

  const qrUrl =
    `https://img.vietqr.io/image/${bankBin}-${accountNo}-compact2.png` +
    `?amount=${amount}&addInfo=${encodeURIComponent(orderNumber)}` +
    `&accountName=${encodeURIComponent(accountName)}`;

  // Payment isn't self-confirmed here — poll until an admin (or a future
  // automated webhook) marks the order PAID, then continue to the same
  // result page VNPay/mock payments land on.
  const { data: order } = useQuery({
    queryKey: ["bank-transfer-order-status", orderId],
    queryFn: () => commerceApi.getOrder(orderId),
    enabled: !!orderId,
    refetchInterval: 4000,
  });

  useEffect(() => {
    if (order?.status === "PAID") {
      window.location.href = `/checkout/result?vnp_ResponseCode=00&vnp_TxnRef=${orderNumber}`;
    }
  }, [order?.status, orderNumber]);

  return (
    <div className="min-h-screen bg-gray-50 flex items-center justify-center px-4 py-10">
      <div className="w-full max-w-md">
        <div className="mb-4 flex items-center gap-2 rounded-xl bg-blue-50 border border-blue-200 px-4 py-2.5 text-sm text-blue-700">
          <Landmark className="h-4 w-4 shrink-0" />
          <span>Chuyển khoản ngân hàng — quét mã QR bên dưới</span>
        </div>

        <div className="bg-white rounded-2xl border border-gray-200 shadow-sm overflow-hidden">
          <div className="bg-gradient-to-r from-brand-600 to-brand-500 px-6 py-5 flex items-center gap-3">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-white/20">
              <ShieldCheck className="h-5 w-5 text-white" />
            </div>
            <div>
              <p className="text-xs text-white/70 font-medium">Thanh toán</p>
              <p className="text-lg font-bold text-white">Chuyển khoản VietQR</p>
            </div>
          </div>

          <div className="px-6 py-5 border-b border-gray-100 space-y-3">
            <h2 className="text-sm font-semibold text-gray-500 uppercase tracking-wide">Chi tiết đơn hàng</h2>
            <div className="flex justify-between text-sm">
              <span className="text-gray-500">Mã đơn hàng</span>
              <span className="font-mono font-medium text-gray-800">{orderNumber}</span>
            </div>
            <div className="flex justify-between items-center pt-2 border-t border-gray-100">
              <span className="font-semibold text-gray-700">Tổng thanh toán</span>
              <span className="text-xl font-extrabold text-brand-700">{formatPrice(amount, "VND")}</span>
            </div>
          </div>

          <div className="px-6 py-6 flex flex-col items-center gap-3 border-b border-gray-100">
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img
              src={qrUrl}
              alt="Mã QR chuyển khoản"
              className="w-56 h-56 rounded-lg border border-gray-200"
            />
            <p className="text-xs text-gray-500 text-center">
              Mở app ngân hàng bất kỳ, quét mã — số tiền và nội dung chuyển khoản
              đã được điền sẵn. Vui lòng giữ nguyên nội dung để đơn được xác nhận đúng.
            </p>
          </div>

          <div className="px-6 py-5 flex items-center justify-center gap-2 text-sm text-gray-500">
            <Loader2 className="h-4 w-4 animate-spin" />
            Đang chờ xác nhận thanh toán...
          </div>

          <div className="px-6 pb-4 text-center">
            <p className="text-xs text-gray-400">
              Sau khi chuyển khoản, đơn hàng sẽ được xác nhận trong ít phút. Trang này
              sẽ tự chuyển tiếp khi thanh toán được ghi nhận.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}

export default function BankTransferPaymentPage() {
  return (
    <Suspense fallback={
      <div className="min-h-screen flex items-center justify-center">
        <Loader2 className="h-8 w-8 animate-spin text-brand-600" />
      </div>
    }>
      <BankTransferContent />
    </Suspense>
  );
}
