"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import {
  Package, Plus, FileText, ShoppingBag, TrendingUp, Eye,
  BarChart3, Crown, ArrowUpRight,
} from "lucide-react";
import { adminApi } from "@/lib/api-client";
import { formatPrice } from "@/lib/utils";
import { Spinner } from "@/components/ui/spinner";

// ── Helpers ───────────────────────────────────────────────────────────────────

function fmtMonth(m: string) {
  const [y, mo] = m.split("-");
  const d = new Date(Number(y), Number(mo) - 1);
  return d.toLocaleDateString("vi-VN", { month: "short", year: "2-digit" });
}

// ── Sub-components ────────────────────────────────────────────────────────────

function StatCard({
  icon, label, value, sub, color = "brand",
}: {
  icon: React.ReactNode;
  label: string;
  value: React.ReactNode;
  sub?: string;
  color?: "brand" | "green" | "purple" | "amber";
}) {
  const bg: Record<string, string> = {
    brand: "bg-brand-50 border-brand-100",
    green: "bg-green-50 border-green-100",
    purple: "bg-purple-50 border-purple-100",
    amber: "bg-amber-50 border-amber-100",
  };
  return (
    <div className={`card p-5 border ${bg[color]}`}>
      <div className="flex items-center gap-2 mb-3">{icon}
        <p className="text-sm text-gray-500">{label}</p>
      </div>
      <p className="text-3xl font-bold text-gray-900 leading-none">{value}</p>
      {sub && <p className="text-xs text-gray-400 mt-1">{sub}</p>}
    </div>
  );
}

function SectionTitle({ icon, title }: { icon: React.ReactNode; title: string }) {
  return (
    <div className="flex items-center gap-2 mb-3">
      {icon}
      <h2 className="text-sm font-semibold text-gray-700 uppercase tracking-wide">{title}</h2>
    </div>
  );
}

// ── Main page ─────────────────────────────────────────────────────────────────

export default function AdminDashboard() {
  const { data: stats, isLoading } = useQuery({
    queryKey: ["admin-dashboard-stats"],
    queryFn: () => adminApi.getDashboardStats(),
    staleTime: 60_000,
  });

  return (
    <div className="p-8 max-w-6xl space-y-10">
      <div>
        <h1 className="text-2xl font-bold text-gray-900 mb-1">Dashboard</h1>
        <p className="text-sm text-gray-500">Tổng quan quản trị ScoreVerse</p>
      </div>

      {isLoading ? (
        <div className="flex justify-center py-16"><Spinner className="h-8 w-8" /></div>
      ) : (
        <>
          {/* ── Summary cards ─────────────────────────────────────────────── */}
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <StatCard
              color="brand"
              icon={<Package className="h-5 w-5 text-brand-600" />}
              label="Sản phẩm đã xuất bản"
              value={stats?.totalPublishedProducts ?? "—"}
            />
            <StatCard
              color="green"
              icon={<ShoppingBag className="h-5 w-5 text-green-600" />}
              label="Đơn hàng đã thanh toán"
              value={stats?.totalPaidOrders ?? "—"}
            />
            <StatCard
              color="amber"
              icon={<TrendingUp className="h-5 w-5 text-amber-600" />}
              label="Doanh thu bán nhạc"
              value={stats ? formatPrice(stats.totalProductRevenue, "VND") : "—"}
              sub="Tất cả thời gian"
            />
            <StatCard
              color="purple"
              icon={<Crown className="h-5 w-5 text-purple-600" />}
              label="Doanh thu gói Subscription"
              value={stats ? formatPrice(stats.totalSubscriptionRevenue, "VND") : "—"}
              sub="Tất cả thời gian"
            />
          </div>

          {/* ── Monthly revenue ────────────────────────────────────────────── */}
          <div>
            <SectionTitle icon={<BarChart3 className="h-4 w-4 text-gray-500" />} title="Doanh thu hàng tháng (12 tháng gần nhất)" />
            {!stats?.monthlyRevenue?.length ? (
              <p className="text-sm text-gray-400 text-center py-6">Chưa có dữ liệu</p>
            ) : (
              <div className="card overflow-x-auto">
                <table className="w-full text-sm">
                  <thead className="border-b border-gray-200 bg-gray-50">
                    <tr>
                      <th className="px-4 py-3 text-left font-medium text-gray-500">Tháng</th>
                      <th className="px-4 py-3 text-right font-medium text-gray-500">Đơn bán nhạc</th>
                      <th className="px-4 py-3 text-right font-medium text-gray-500">Doanh thu nhạc</th>
                      <th className="px-4 py-3 text-right font-medium text-gray-500">Doanh thu gói</th>
                      <th className="px-4 py-3 text-right font-medium text-gray-500">Tổng cộng</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {stats.monthlyRevenue.map((row) => (
                      <tr key={row.month} className="hover:bg-gray-50">
                        <td className="px-4 py-3 font-medium text-gray-900">{fmtMonth(row.month)}</td>
                        <td className="px-4 py-3 text-right text-gray-600">{row.purchaseCount}</td>
                        <td className="px-4 py-3 text-right font-medium text-amber-700">
                          {formatPrice(row.productRevenue, "VND")}
                        </td>
                        <td className="px-4 py-3 text-right font-medium text-purple-700">
                          {formatPrice(row.subscriptionRevenue, "VND")}
                        </td>
                        <td className="px-4 py-3 text-right font-semibold text-gray-900">
                          {formatPrice(row.productRevenue + row.subscriptionRevenue, "VND")}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          {/* ── Top selling + Top viewed ────────────────────────────────────── */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            {/* Best-selling */}
            <div>
              <SectionTitle icon={<TrendingUp className="h-4 w-4 text-amber-500" />} title="Sản phẩm bán chạy" />
              <div className="card divide-y divide-gray-100">
                {!stats?.topSellingProducts?.length ? (
                  <p className="px-4 py-6 text-sm text-gray-400 text-center">Chưa có dữ liệu</p>
                ) : (
                  stats.topSellingProducts.map((p, i) => (
                    <div key={p.slug + i} className="flex items-center gap-3 px-4 py-3 hover:bg-gray-50">
                      <span className="flex-shrink-0 w-6 h-6 rounded-full bg-amber-100 text-amber-700 text-xs font-bold flex items-center justify-center">
                        {i + 1}
                      </span>
                      <div className="flex-1 min-w-0">
                        <p className="font-medium text-gray-900 truncate text-sm">{p.title}</p>
                        <p className="text-xs text-gray-400">{p.count} bản đã bán</p>
                      </div>
                      <span className="text-sm font-semibold text-amber-700 shrink-0">
                        {p.revenue != null ? formatPrice(p.revenue, "VND") : ""}
                      </span>
                    </div>
                  ))
                )}
              </div>
            </div>

            {/* Most viewed */}
            <div>
              <SectionTitle icon={<Eye className="h-4 w-4 text-brand-500" />} title="Sản phẩm được xem nhiều nhất" />
              <div className="card divide-y divide-gray-100">
                {!stats?.topViewedProducts?.length ? (
                  <p className="px-4 py-6 text-sm text-gray-400 text-center">Chưa có dữ liệu</p>
                ) : (
                  stats.topViewedProducts.map((p, i) => (
                    <div key={p.slug + i} className="flex items-center gap-3 px-4 py-3 hover:bg-gray-50">
                      <span className="flex-shrink-0 w-6 h-6 rounded-full bg-brand-100 text-brand-700 text-xs font-bold flex items-center justify-center">
                        {i + 1}
                      </span>
                      <div className="flex-1 min-w-0">
                        <p className="font-medium text-gray-900 truncate text-sm">{p.title}</p>
                        <p className="text-xs text-gray-400">{p.count.toLocaleString("vi-VN")} lượt xem</p>
                      </div>
                      <Link href={`/products/${p.slug}`} target="_blank"
                        className="text-gray-400 hover:text-brand-600 shrink-0">
                        <ArrowUpRight className="h-4 w-4" />
                      </Link>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>

          {/* ── Quick actions ──────────────────────────────────────────────── */}
          <div>
            <h2 className="text-sm font-semibold text-gray-500 uppercase tracking-wide mb-3">Thao tác nhanh</h2>
            <div className="flex flex-wrap gap-3">
              <Link href="/admin/products/new" className="btn-primary gap-2">
                <Plus className="h-4 w-4" /> Thêm sản phẩm mới
              </Link>
              <Link href="/admin/products" className="btn-outline gap-2">
                <Package className="h-4 w-4" /> Quản lý sản phẩm
              </Link>
              <Link href="/admin/cms" className="btn-outline gap-2">
                <FileText className="h-4 w-4" /> Quản lý CMS
              </Link>
              <Link href="/admin/orders" className="btn-outline gap-2">
                <ShoppingBag className="h-4 w-4" /> Quản lý đơn hàng
              </Link>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
