"use client";

import { use } from "react";
import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { ArrowLeft, Package } from "lucide-react";
import { commerceApi } from "@/lib/api-client";
import { formatPrice, formatDateTime, orderStatusLabel } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";

const statusClass: Record<string, string> = {
  PENDING: "badge-yellow",
  PAID: "badge-green",
  FAILED: "badge-red",
  CANCELLED: "badge-gray",
  REFUNDED: "badge-gray",
};

export default function OrderDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);

  const { data: order, isLoading } = useQuery({
    queryKey: ["order", id],
    queryFn: () => commerceApi.getOrder(id),
  });

  if (isLoading) return <PageSpinner />;
  if (!order) return <div className="text-center py-20 text-gray-500">Không tìm thấy đơn hàng.</div>;

  return (
    <div className="mx-auto max-w-2xl px-4 py-8 sm:px-6">
      <Link href="/account/orders" className="flex items-center gap-2 text-sm text-gray-500 hover:text-gray-700 mb-6">
        <ArrowLeft className="h-4 w-4" /> Quay lại đơn hàng
      </Link>

      <div className="card p-6">
        <div className="flex items-start justify-between mb-6">
          <div>
            <h1 className="text-xl font-bold text-gray-900">Đơn hàng #{order.orderNumber}</h1>
            <p className="text-sm text-gray-400 mt-1">{formatDateTime(order.createdAt)}</p>
          </div>
          <span className={`badge ${statusClass[order.status] ?? "badge-gray"} text-sm py-1 px-3`}>
            {orderStatusLabel(order.status)}
          </span>
        </div>

        {/* Items */}
        <div className="divide-y divide-gray-100 mb-6">
          {order.items.map((item) => (
            <div key={item.id} className="flex items-center justify-between py-3">
              <div>
                <p className="text-sm font-medium text-gray-900">{item.productTitle}</p>
                <p className="text-xs text-gray-500">{item.variantTitle} × {item.quantity}</p>
              </div>
              <span className="text-sm font-semibold text-gray-800">
                {formatPrice(item.unitPrice * item.quantity, "VND")}
              </span>
            </div>
          ))}
        </div>

        {/* Total */}
        <div className="flex justify-between items-center pt-4 border-t border-gray-100">
          <span className="font-bold text-gray-900">Tổng cộng</span>
          <span className="text-xl font-bold text-brand-700">{formatPrice(order.totalAmount, order.currency)}</span>
        </div>

        {/* Actions */}
        {order.status === "PAID" && (
          <Link href="/account/library" className="btn-primary w-full mt-6">
            <Package className="h-4 w-4" />
            Xem thư viện của tôi
          </Link>
        )}
      </div>
    </div>
  );
}
