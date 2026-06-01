"use client";

import Link from "next/link";
import { useQuery } from "@tanstack/react-query";
import { Package, Plus, FileText, ShoppingBag } from "lucide-react";
import { catalogApi } from "@/lib/api-client";

export default function AdminDashboard() {
  const { data: products } = useQuery({
    queryKey: ["admin-products-count"],
    queryFn: () => catalogApi.listProducts({ page: 0, size: 1 }),
  });

  return (
    <div className="p-8">
      <h1 className="text-2xl font-bold text-gray-900 mb-2">Dashboard</h1>
      <p className="text-sm text-gray-500 mb-8">Tổng quan quản trị ScoreVerse</p>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-10">
        <StatCard
          icon={<Package className="h-5 w-5 text-brand-600" />}
          label="Sản phẩm đã xuất bản"
          value={products?.totalElements}
        />
        <StatCard
          icon={<ShoppingBag className="h-5 w-5 text-green-600" />}
          label="Đơn hàng"
          value={undefined}
          hint="Tra cứu theo ID"
        />
        <StatCard
          icon={<FileText className="h-5 w-5 text-purple-600" />}
          label="Trang CMS"
          value={undefined}
          hint="Quản lý nội dung"
        />
      </div>

      <h2 className="text-sm font-semibold text-gray-500 uppercase tracking-wide mb-3">
        Thao tác nhanh
      </h2>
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
          <ShoppingBag className="h-4 w-4" /> Hoàn tiền đơn hàng
        </Link>
      </div>
    </div>
  );
}

function StatCard({
  icon,
  label,
  value,
  hint,
}: {
  icon: React.ReactNode;
  label: string;
  value: number | undefined;
  hint?: string;
}) {
  return (
    <div className="card p-5">
      <div className="flex items-center gap-2 mb-3">
        {icon}
        <p className="text-sm text-gray-500">{label}</p>
      </div>
      {value !== undefined ? (
        <p className="text-3xl font-bold text-gray-900">{value}</p>
      ) : (
        <p className="text-sm text-gray-400">{hint ?? "—"}</p>
      )}
    </div>
  );
}
