"use client";

import { useState } from "react";
import Link from "next/link";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Plus, Pencil, EyeOff } from "lucide-react";
import { catalogApi, adminApi } from "@/lib/api-client";
import { formatPrice } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";

export default function AdminProductsPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);

  const { data, isLoading } = useQuery({
    queryKey: ["admin-products-list", page],
    queryFn: () => catalogApi.listProducts({ page, size: 20 }),
  });

  const unpublishMut = useMutation({
    mutationFn: (id: string) => adminApi.unpublishProduct(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-products-list"] }),
  });

  if (isLoading) return <PageSpinner />;

  return (
    <div className="p-8">
      <div className="flex items-start justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Sản phẩm</h1>
          <p className="text-sm text-gray-500 mt-1">
            {data?.totalElements ?? 0} sản phẩm đã xuất bản
          </p>
        </div>
        <Link href="/admin/products/new" className="btn-primary gap-2">
          <Plus className="h-4 w-4" /> Thêm mới
        </Link>
      </div>

      <div className="card overflow-hidden">
        <table className="w-full text-sm">
          <thead className="border-b border-gray-200 bg-gray-50">
            <tr>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Tiêu đề / Slug</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Loại</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Giá từ</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Tags</th>
              <th className="px-4 py-3 text-right font-medium text-gray-500">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {data?.items.map((product) => (
              <tr key={product.id} className="hover:bg-gray-50 transition-colors">
                <td className="px-4 py-3">
                  <p className="font-medium text-gray-900">{product.title}</p>
                  <p className="text-xs text-gray-400 font-mono mt-0.5">{product.slug}</p>
                </td>
                <td className="px-4 py-3">
                  <span className="badge badge-gray">{product.productType}</span>
                </td>
                <td className="px-4 py-3 font-medium text-gray-900">
                  {product.minPriceAmount != null
                    ? formatPrice(product.minPriceAmount, product.currency ?? "VND")
                    : "—"}
                </td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-1">
                    {product.tags.slice(0, 3).map((t) => (
                      <span key={t} className="badge badge-purple text-[11px]">{t}</span>
                    ))}
                    {product.tags.length > 3 && (
                      <span className="badge badge-gray text-[11px]">+{product.tags.length - 3}</span>
                    )}
                  </div>
                </td>
                <td className="px-4 py-3">
                  <div className="flex items-center justify-end gap-1">
                    <Link
                      href={`/admin/products/${product.id}`}
                      className="btn-ghost p-1.5 text-gray-500 hover:text-brand-700"
                      title="Chỉnh sửa"
                    >
                      <Pencil className="h-4 w-4" />
                    </Link>
                    <button
                      onClick={() => unpublishMut.mutate(product.id)}
                      disabled={unpublishMut.isPending}
                      className="btn-ghost p-1.5 text-gray-500 hover:text-red-600"
                      title="Hủy xuất bản"
                    >
                      <EyeOff className="h-4 w-4" />
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {(data?.items.length ?? 0) === 0 && (
          <div className="py-16 text-center text-gray-400">
            <p className="mb-3">Chưa có sản phẩm nào được xuất bản.</p>
            <Link href="/admin/products/new" className="btn-primary inline-flex gap-2">
              <Plus className="h-4 w-4" /> Tạo sản phẩm đầu tiên
            </Link>
          </div>
        )}
      </div>

      {(data?.totalPages ?? 0) > 1 && (
        <div className="mt-6 flex items-center justify-center gap-2">
          <button
            onClick={() => setPage((p) => p - 1)}
            disabled={page === 0}
            className="btn-outline px-4"
          >
            ← Trước
          </button>
          <span className="text-sm text-gray-500">
            Trang {page + 1} / {data?.totalPages}
          </span>
          <button
            onClick={() => setPage((p) => p + 1)}
            disabled={page >= (data?.totalPages ?? 1) - 1}
            className="btn-outline px-4"
          >
            Tiếp →
          </button>
        </div>
      )}
    </div>
  );
}
