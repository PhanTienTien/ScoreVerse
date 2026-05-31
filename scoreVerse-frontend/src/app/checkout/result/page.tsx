"use client";

import { Suspense, useEffect, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { CheckCircle, XCircle, Library } from "lucide-react";
import { useCartStore } from "@/store/cart";
import { PageSpinner, Spinner } from "@/components/ui/spinner";

function ResultContent() {
  const searchParams = useSearchParams();
  const clearLocalCart = useCartStore((s) => s.clearLocalCart);
  const fetchCart = useCartStore((s) => s.fetchCart);

  const vnpResponseCode = searchParams.get("vnp_ResponseCode");
  const txnRef = searchParams.get("vnp_TxnRef");
  const status = searchParams.get("status");
  const [ready, setReady] = useState(false);

  const isSuccess = vnpResponseCode === "00" || status === "success";

  useEffect(() => {
    const t = setTimeout(async () => {
      if (isSuccess) { clearLocalCart(); await fetchCart(); }
      setReady(true);
    }, 600);
    return () => clearTimeout(t);
  }, [isSuccess, clearLocalCart, fetchCart]);

  if (!ready) {
    return (
      <div className="flex min-h-[400px] items-center justify-center">
        <div className="text-center">
          <Spinner className="h-10 w-10 mx-auto mb-4" />
          <p className="text-gray-500">Đang xử lý kết quả thanh toán...</p>
        </div>
      </div>
    );
  }

  if (isSuccess) {
    return (
      <div className="flex min-h-[500px] items-center justify-center px-4">
        <div className="text-center max-w-md">
          <CheckCircle className="h-16 w-16 text-green-500 mx-auto mb-4" />
          <h1 className="text-2xl font-bold text-gray-900 mb-2">Thanh toán thành công!</h1>
          {txnRef && <p className="text-gray-500 mb-1">Mã đơn hàng: <span className="font-mono font-medium text-gray-700">{txnRef}</span></p>}
          <p className="text-sm text-gray-400 mb-8">Bạn có thể tải xuống và nghe nhạc trong thư viện của mình.</p>
          <div className="flex flex-col sm:flex-row gap-3 justify-center">
            <Link href="/account/library" className="btn-primary py-3 px-6"><Library className="h-4 w-4" />Vào thư viện</Link>
            <Link href="/catalog" className="btn-outline py-3 px-6">Tiếp tục mua sắm</Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex min-h-[500px] items-center justify-center px-4">
      <div className="text-center max-w-md">
        <XCircle className="h-16 w-16 text-red-400 mx-auto mb-4" />
        <h1 className="text-2xl font-bold text-gray-900 mb-2">
          {status === "invalid_signature" ? "Lỗi xác thực thanh toán" : "Thanh toán không thành công"}
        </h1>
        <p className="text-gray-500 mb-8">
          {status === "invalid_signature"
            ? "Phản hồi từ VNPay không hợp lệ. Vui lòng liên hệ hỗ trợ nếu bị trừ tiền."
            : vnpResponseCode ? `Mã lỗi: ${vnpResponseCode}. Đơn hàng sẽ tự động hủy.` : "Giao dịch bị hủy."}
        </p>
        <div className="flex flex-col sm:flex-row gap-3 justify-center">
          <Link href="/cart" className="btn-primary">Thử lại</Link>
          <Link href="/catalog" className="btn-outline">Về catalog</Link>
        </div>
      </div>
    </div>
  );
}

export default function CheckoutResultPage() {
  return <Suspense fallback={<PageSpinner />}><ResultContent /></Suspense>;
}
