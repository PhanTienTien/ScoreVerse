"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { ShieldCheck, CreditCard, ArrowRight } from "lucide-react";
import { useCartStore } from "@/store/cart";
import { useAuthStore } from "@/store/auth";
import { commerceApi, ApiClientError } from "@/lib/api-client";
import { formatPrice } from "@/lib/utils";
import { PageSpinner, Spinner } from "@/components/ui/spinner";
import { ErrorMessage } from "@/components/ui/error-message";

export default function CheckoutPage() {
  const router = useRouter();
  const { isAuthenticated, isLoading: authLoading } = useAuthStore();
  const { cart, fetchCart } = useCartStore();
  const [processing, setProcessing] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    if (isAuthenticated) fetchCart();
    else if (!authLoading) router.replace("/auth/login");
  }, [isAuthenticated, authLoading, fetchCart, router]);

  const handleCheckout = async () => {
    setError("");
    setProcessing(true);
    try {
      const res = await commerceApi.checkout();
      // Redirect to VNPay
      window.location.href = res.vnpayPaymentUrl;
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : "Có lỗi khi tạo đơn hàng.");
      setProcessing(false);
    }
  };

  if (authLoading || !cart) return <PageSpinner />;

  const lines = cart.lines;
  if (lines.length === 0) { router.replace("/cart"); return null; }

  return (
    <div className="mx-auto max-w-2xl px-4 py-12 sm:px-6">
      <h1 className="text-2xl font-bold text-gray-900 mb-8">Xác nhận đơn hàng</h1>

      {/* Items */}
      <div className="card divide-y divide-gray-100 mb-6">
        {lines.map((line) => (
          <div key={line.id} className="flex justify-between items-center p-4 text-sm">
            <div>
              <p className="font-medium text-gray-900">{line.productTitle}</p>
              <p className="text-gray-500">{line.variantTitle} × {line.quantity}</p>
            </div>
            <span className="font-semibold text-gray-900">{formatPrice(line.lineTotal, line.currency)}</span>
          </div>
        ))}
        <div className="flex justify-between items-center p-4 bg-gray-50">
          <span className="font-bold text-gray-900">Tổng cộng</span>
          <span className="text-xl font-bold text-brand-700">{formatPrice(cart.subtotal, cart.currency)}</span>
        </div>
      </div>

      {error && <div className="mb-4"><ErrorMessage message={error} /></div>}

      {/* Payment info */}
      <div className="card p-4 mb-6">
        <div className="flex items-center gap-3 text-sm text-gray-600">
          <CreditCard className="h-5 w-5 text-blue-500 shrink-0" />
          <div>
            <p className="font-medium text-gray-900">Thanh toán qua VNPay</p>
            <p>Hỗ trợ thẻ ATM nội địa, Visa, Mastercard, ví điện tử MoMo, ZaloPay...</p>
          </div>
        </div>
      </div>

      <div className="flex items-center gap-2 text-xs text-gray-400 mb-6">
        <ShieldCheck className="h-4 w-4 text-green-500" />
        Thanh toán được bảo mật bởi VNPay. Chúng tôi không lưu thông tin thẻ của bạn.
      </div>

      <button onClick={handleCheckout} disabled={processing} className="btn-primary w-full py-4 text-base">
        {processing ? (
          <><Spinner className="h-4 w-4" /> Đang chuyển đến VNPay...</>
        ) : (
          <>Thanh toán {formatPrice(cart.subtotal, cart.currency)} <ArrowRight className="h-4 w-4" /></>
        )}
      </button>
    </div>
  );
}
