"use client";

import { useEffect } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { Package } from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { commerceApi } from "@/lib/api-client";
import { formatPrice, formatDateTime, orderStatusLabel } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";
import { EmptyState } from "@/components/ui/empty-state";

const statusClass: Record<string, string> = {
  PENDING: "badge-yellow",
  PAID: "badge-green",
  FAILED: "badge-red",
  CANCELLED: "badge-gray",
  REFUNDED: "badge-gray",
};

export default function OrdersPage() {
  const router = useRouter();
  const { isAuthenticated, isLoading: authLoading } = useAuthStore();

  useEffect(() => {
    if (!authLoading && !isAuthenticated) router.replace("/auth/login");
  }, [isAuthenticated, authLoading, router]);

  const { data: orders, isLoading } = useQuery({
    queryKey: ["orders"],
    queryFn: commerceApi.listOrders,
    enabled: isAuthenticated,
  });

  if (authLoading || isLoading) return <PageSpinner />;

  return (
    <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6">
      <h1 className="text-2xl font-bold text-gray-900 mb-8">Lịch sử đơn hàng</h1>

      {(!orders || orders.length === 0) ? (
        <EmptyState
          icon={<Package className="h-16 w-16" />}
          title="Chưa có đơn hàng nào"
          description="Mua bản nhạc đầu tiên của bạn ngay hôm nay!"
          action={<Link href="/catalog" className="btn-primary">Khám phá catalog</Link>}
        />
      ) : (
        <div className="space-y-4">
          {orders.map((order) => (
            <Link key={order.id} href={`/account/orders/${order.id}`}
              className="card p-5 flex items-center justify-between hover:shadow-md transition-shadow group">
              <div className="min-w-0">
                <div className="flex items-center gap-3 mb-1">
                  <span className="font-mono text-sm font-medium text-gray-700">{order.orderNumber}</span>
                  <span className={`badge ${statusClass[order.status] ?? "badge-gray"}`}>
                    {orderStatusLabel(order.status)}
                  </span>
                  {order.orderType === "SUBSCRIPTION" && (
                    <span className="badge badge-purple">Pro</span>
                  )}
                </div>
                <p className="text-xs text-gray-400">{formatDateTime(order.createdAt)}</p>
              </div>
              <div className="text-right shrink-0 ml-4">
                <p className="font-bold text-brand-700">{formatPrice(order.totalAmount, order.currency)}</p>
                <p className="text-xs text-gray-400 group-hover:text-brand-600 transition-colors">Xem chi tiết →</p>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
