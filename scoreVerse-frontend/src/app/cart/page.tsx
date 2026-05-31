"use client";

import { useEffect } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { Trash2, Plus, Minus, ShoppingBag } from "lucide-react";
import { useCartStore } from "@/store/cart";
import { useAuthStore } from "@/store/auth";
import { formatPrice } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";
import { EmptyState } from "@/components/ui/empty-state";

export default function CartPage() {
  const router = useRouter();
  const { isAuthenticated, isLoading: authLoading } = useAuthStore();
  const { cart, isLoading, fetchCart, updateItem, removeItem } = useCartStore();

  useEffect(() => {
    if (isAuthenticated) fetchCart();
  }, [isAuthenticated, fetchCart]);

  if (authLoading || isLoading) return <PageSpinner />;

  if (!isAuthenticated) {
    return (
      <EmptyState
        icon={<ShoppingBag className="h-16 w-16" />}
        title="Đăng nhập để xem giỏ hàng"
        action={<Link href="/auth/login" className="btn-primary">Đăng nhập</Link>}
        className="min-h-[400px]"
      />
    );
  }

  const lines = cart?.lines ?? [];
  const subtotal = cart?.subtotal ?? 0;
  const currency = cart?.currency ?? "VND";

  if (lines.length === 0) {
    return (
      <EmptyState
        icon={<ShoppingBag className="h-16 w-16" />}
        title="Giỏ hàng trống"
        description="Hãy thêm bản nhạc vào giỏ hàng để tiếp tục."
        action={<Link href="/catalog" className="btn-primary">Khám phá catalog</Link>}
        className="min-h-[400px]"
      />
    );
  }

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6 lg:px-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-8">Giỏ hàng</h1>

      <div className="grid grid-cols-1 gap-8 lg:grid-cols-3">
        {/* Items */}
        <div className="lg:col-span-2 space-y-4">
          {lines.map((line) => (
            <div key={line.id} className="card p-4 flex gap-4">
              <div className="h-14 w-14 rounded-lg bg-brand-100 flex items-center justify-center shrink-0">
                <ShoppingBag className="h-6 w-6 text-brand-500" />
              </div>
              <div className="flex-1 min-w-0">
                <p className="font-medium text-gray-900 truncate">{line.productTitle}</p>
                <p className="text-sm text-gray-500 truncate">{line.variantTitle}</p>
                <p className="text-sm font-semibold text-brand-700 mt-1">
                  {formatPrice(line.unitPrice, line.currency)}
                </p>
              </div>
              <div className="flex flex-col items-end justify-between shrink-0">
                <button onClick={() => removeItem(line.id)}
                  className="text-gray-400 hover:text-red-500 transition-colors p-1">
                  <Trash2 className="h-4 w-4" />
                </button>
                <div className="flex items-center gap-2">
                  <button onClick={() => line.quantity > 1 ? updateItem(line.id, line.quantity - 1) : removeItem(line.id)}
                    className="p-1 text-gray-400 hover:text-gray-600">
                    <Minus className="h-3.5 w-3.5" />
                  </button>
                  <span className="text-sm font-medium w-4 text-center">{line.quantity}</span>
                  <button onClick={() => updateItem(line.id, line.quantity + 1)}
                    className="p-1 text-gray-400 hover:text-gray-600">
                    <Plus className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>

        {/* Summary */}
        <div>
          <div className="card p-5 sticky top-20">
            <h2 className="font-semibold text-gray-900 mb-4">Tóm tắt đơn hàng</h2>
            <div className="space-y-2 text-sm">
              {lines.map((line) => (
                <div key={line.id} className="flex justify-between text-gray-600">
                  <span className="truncate max-w-[150px]">{line.productTitle}</span>
                  <span>{formatPrice(line.lineTotal, line.currency)}</span>
                </div>
              ))}
              <hr className="my-2" />
              <div className="flex justify-between font-bold text-gray-900 text-base">
                <span>Tổng cộng</span>
                <span className="text-brand-700">{formatPrice(subtotal, currency)}</span>
              </div>
            </div>
            <Link href="/checkout" className="btn-primary w-full mt-5 py-3">
              Thanh toán ngay →
            </Link>
            <Link href="/catalog" className="btn-ghost w-full mt-2 text-sm">
              Tiếp tục mua sắm
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
}
