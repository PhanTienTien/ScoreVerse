"use client";

import { useState, useEffect } from "react";
import Link from "next/link";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Plus, Pencil, EyeOff, Eye, Trash2, Search, X, ChevronLeft, ChevronRight } from "lucide-react";
import { adminApi } from "@/lib/api-client";
import { formatPrice, formatDateTime } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";
import { cn } from "@/lib/utils";
import { useDebounce } from "@/lib/use-debounce";
import type { ProductStatus } from "@/lib/types";

const STATUS_CONFIG: Record<ProductStatus, { label: string; cls: string }> = {
  DRAFT:     { label: "Nháp",        cls: "badge-yellow" },
  PUBLISHED: { label: "Đã xuất bản", cls: "badge-green"  },
  ARCHIVED:  { label: "Lưu trữ",     cls: "badge-gray"   },
};

export default function AdminProductsPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState<string>("");
  const [liturgicalFilter, setLiturgicalFilter] = useState("");

  const debouncedSearch = useDebounce(search, 350);
  const debouncedLiturgical = useDebounce(liturgicalFilter, 350);

  // Reset to page 0 whenever debounced text filters change
  useEffect(() => { setPage(0); }, [debouncedSearch, debouncedLiturgical]);

  const hasFilters = !!(search || statusFilter || liturgicalFilter);

  const clearFilters = () => {
    setSearch("");
    setStatusFilter("");
    setLiturgicalFilter("");
    setPage(0);
  };

  const { data, isLoading } = useQuery({
    queryKey: ["admin-products-list", page, debouncedSearch, statusFilter, debouncedLiturgical],
    queryFn: () => adminApi.listProducts(page, 10, debouncedSearch || undefined, statusFilter || undefined, debouncedLiturgical || undefined),
  });

  const publishMut = useMutation({
    mutationFn: (id: string) => adminApi.publishProduct(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-products-list"] }),
  });

  const unpublishMut = useMutation({
    mutationFn: (id: string) => adminApi.unpublishProduct(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-products-list"] }),
  });

  const deleteMut = useMutation({
    mutationFn: (id: string) => adminApi.deleteProduct(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-products-list"] }),
  });

  const isPending = publishMut.isPending || unpublishMut.isPending;

  if (isLoading) return <PageSpinner />;

  return (
    <div className="p-8">
      <div className="flex items-start justify-between mb-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Sản phẩm</h1>
          <p className="text-sm text-gray-500 mt-1">
            {data?.totalElements ?? 0} sản phẩm{hasFilters ? " (đang lọc)" : ""}
          </p>
        </div>
        <Link href="/admin/products/new" className="btn-primary gap-2">
          <Plus className="h-4 w-4" /> Thêm mới
        </Link>
      </div>

      {/* Search & Filter bar */}
      <div className="flex flex-wrap gap-2 mb-5">
        <div className="relative flex-1 min-w-[200px]">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-gray-400 pointer-events-none" />
          <input
            className="input pl-9 text-sm w-full"
            placeholder="Tìm theo tiêu đề..."
            value={search}
            onChange={(e) => { setSearch(e.target.value); }}
          />
          {search && search !== debouncedSearch && (
            <span className="absolute right-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 rounded-full border-2 border-gray-300 border-t-brand-500 animate-spin" />
          )}
        </div>
        <select
          className="input text-sm w-44"
          value={statusFilter}
          onChange={(e) => { setStatusFilter(e.target.value); setPage(0); }}
        >
          <option value="">Tất cả trạng thái</option>
          <option value="DRAFT">Nháp</option>
          <option value="PUBLISHED">Đã xuất bản</option>
          <option value="ARCHIVED">Lưu trữ</option>
        </select>
        <div className="relative w-52">
          <input
            className="input text-sm w-full"
            placeholder="Vị trí phụng vụ..."
            value={liturgicalFilter}
            onChange={(e) => { setLiturgicalFilter(e.target.value); }}
          />
          {liturgicalFilter && liturgicalFilter !== debouncedLiturgical && (
            <span className="absolute right-3 top-1/2 -translate-y-1/2 h-3.5 w-3.5 rounded-full border-2 border-gray-300 border-t-brand-500 animate-spin" />
          )}
        </div>
        {hasFilters && (
          <button onClick={clearFilters} className="btn-outline text-sm gap-1.5">
            <X className="h-3.5 w-3.5" /> Xóa bộ lọc
          </button>
        )}
      </div>

      <div className="card overflow-hidden">
        <table className="w-full text-sm">
          <thead className="border-b border-gray-200 bg-gray-50">
            <tr>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Tiêu đề / Slug</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Trạng thái</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Loại</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Vị trí Phụng vụ</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Giá từ</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Cập nhật</th>
              <th className="px-4 py-3 text-right font-medium text-gray-500">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {data?.items.map((product) => {
              const statusCfg = STATUS_CONFIG[product.status as ProductStatus] ?? STATUS_CONFIG.DRAFT;
              const isPublished = product.status === "PUBLISHED";

              return (
                <tr key={product.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-4 py-3">
                    <p className="font-medium text-gray-900">{product.title}</p>
                    <p className="text-xs text-gray-400 font-mono mt-0.5">{product.slug}</p>
                  </td>
                  <td className="px-4 py-3">
                    <span className={cn("badge", statusCfg.cls)}>{statusCfg.label}</span>
                  </td>
                  <td className="px-4 py-3">
                    <span className="badge badge-gray">{product.productType}</span>
                  </td>
                  <td className="px-4 py-3 text-gray-700">
                    {product.liturgicalPosition
                      ? <span>{product.liturgicalPosition}</span>
                      : <span className="text-gray-400 text-xs">—</span>}
                  </td>
                  <td className="px-4 py-3 font-medium text-gray-900">
                    {product.minPriceAmount != null
                      ? formatPrice(product.minPriceAmount, product.currency ?? "VND")
                      : <span className="text-gray-400 text-xs">Chưa có variant</span>}
                  </td>
                  <td className="px-4 py-3 text-xs text-gray-400">
                    {product.updatedAt ? formatDateTime(product.updatedAt) : "—"}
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
                        onClick={() => { if (confirm(`Xóa sản phẩm "${product.title}"?`)) deleteMut.mutate(product.id); }}
                        disabled={deleteMut.isPending}
                        className="btn-ghost p-1.5 text-gray-500 hover:text-red-600"
                        title="Xóa sản phẩm"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                      {isPublished ? (
                        <button
                          onClick={() => unpublishMut.mutate(product.id)}
                          disabled={isPending}
                          className="btn-ghost p-1.5 text-gray-500 hover:text-red-600"
                          title="Hủy xuất bản"
                        >
                          <EyeOff className="h-4 w-4" />
                        </button>
                      ) : (
                        <button
                          onClick={() => publishMut.mutate(product.id)}
                          disabled={isPending}
                          className="btn-ghost p-1.5 text-gray-500 hover:text-green-600"
                          title="Xuất bản"
                        >
                          <Eye className="h-4 w-4" />
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>

        {(data?.items.length ?? 0) === 0 && (
          <div className="py-16 text-center text-gray-400">
            <p className="mb-3">Chưa có sản phẩm nào.</p>
            <Link href="/admin/products/new" className="btn-primary inline-flex gap-2">
              <Plus className="h-4 w-4" /> Tạo sản phẩm đầu tiên
            </Link>
          </div>
        )}
      </div>

      {(data?.totalPages ?? 0) > 1 && (
        <div className="mt-6 flex items-center justify-center gap-1.5">
          <button onClick={() => setPage(p => p - 1)} disabled={page === 0}
            className="btn-outline p-2 disabled:opacity-40">
            <ChevronLeft className="h-4 w-4" />
          </button>
          {Array.from({ length: data!.totalPages }, (_, i) => i)
            .filter(i => Math.abs(i - page) <= 2 || i === 0 || i === data!.totalPages - 1)
            .reduce<(number | "...")[]>((acc, i, idx, arr) => {
              if (idx > 0 && i - (arr[idx - 1] as number) > 1) acc.push("...");
              acc.push(i);
              return acc;
            }, [])
            .map((p, i) =>
              p === "..." ? (
                <span key={`e${i}`} className="px-1 text-gray-400 text-sm">…</span>
              ) : (
                <button key={p} onClick={() => setPage(p as number)}
                  className={cn("min-w-[36px] h-9 rounded-lg text-sm font-medium transition-colors",
                    p === page
                      ? "bg-brand-600 text-white"
                      : "border border-gray-200 bg-white text-gray-700 hover:border-brand-400 hover:text-brand-700"
                  )}>
                  {(p as number) + 1}
                </button>
              )
            )
          }
          <button onClick={() => setPage(p => p + 1)} disabled={page >= (data?.totalPages ?? 1) - 1}
            className="btn-outline p-2 disabled:opacity-40">
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      )}
    </div>
  );
}
