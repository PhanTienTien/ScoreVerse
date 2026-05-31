"use client";

import { useState, useCallback } from "react";
import { useQuery } from "@tanstack/react-query";
import { Search, SlidersHorizontal, X } from "lucide-react";
import { catalogApi, type ProductSearchParams } from "@/lib/api-client";
import { ProductCard } from "@/components/catalog/product-card";
import { PageSpinner } from "@/components/ui/spinner";
import { EmptyState } from "@/components/ui/empty-state";
import { cn } from "@/lib/utils";

const INSTRUMENTS = ["Piano", "Guitar", "Violin", "Flute", "Cello", "Viola", "Trumpet", "Drum"];
const GENRES = ["Classical", "Pop", "Jazz", "Folk", "Electronic", "Ballad"];
const DIFFICULTIES = [
  { value: "beginner", label: "Mới học" },
  { value: "intermediate", label: "Trung cấp" },
  { value: "advanced", label: "Nâng cao" },
];

export default function CatalogPage() {
  const [params, setParams] = useState<ProductSearchParams>({ page: 0, size: 20 });
  const [filtersOpen, setFiltersOpen] = useState(false);

  const { data, isLoading, isError } = useQuery({
    queryKey: ["products", params],
    queryFn: () => catalogApi.listProducts(params),
  });

  const update = useCallback((patch: Partial<ProductSearchParams>) => {
    setParams((p) => ({ ...p, ...patch, page: 0 }));
  }, []);

  const clearFilters = () =>
    setParams({ q: params.q, page: 0, size: 20 });

  const hasFilters = !!(params.instrument || params.genre || params.difficulty || params.key || params.tag);

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Catalog nhạc bản</h1>
        <p className="mt-1 text-sm text-gray-500">
          {data ? `${data.totalElements} bản nhạc` : "Đang tải..."}
        </p>
      </div>

      {/* Search + filter bar */}
      <div className="flex gap-3 mb-6">
        <div className="relative flex-1">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-gray-400" />
          <input
            className="input pl-9"
            placeholder="Tìm bản nhạc, nhạc cụ, thể loại..."
            value={params.q ?? ""}
            onChange={(e) => update({ q: e.target.value || undefined })}
          />
          {params.q && (
            <button onClick={() => update({ q: undefined })}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600">
              <X className="h-4 w-4" />
            </button>
          )}
        </div>
        <button
          onClick={() => setFiltersOpen((o) => !o)}
          className={cn("btn-outline gap-2", filtersOpen && "border-brand-500 text-brand-700 bg-brand-50")}
        >
          <SlidersHorizontal className="h-4 w-4" />
          Bộ lọc
          {hasFilters && <span className="flex h-4 w-4 items-center justify-center rounded-full bg-brand-600 text-[10px] font-bold text-white">!</span>}
        </button>
      </div>

      {/* Filters panel */}
      {filtersOpen && (
        <div className="card p-5 mb-6">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-sm font-semibold text-gray-900">Bộ lọc</h3>
            {hasFilters && (
              <button onClick={clearFilters} className="text-xs text-brand-700 hover:text-brand-800 font-medium">
                Xóa bộ lọc
              </button>
            )}
          </div>
          <div className="grid grid-cols-1 gap-5 sm:grid-cols-3">
            {/* Instrument */}
            <div>
              <label className="label">Nhạc cụ</label>
              <div className="flex flex-wrap gap-2 mt-1">
                {INSTRUMENTS.map((inst) => (
                  <button key={inst}
                    onClick={() => update({ instrument: params.instrument === inst.toLowerCase() ? undefined : inst.toLowerCase() })}
                    className={cn("badge cursor-pointer text-xs py-1 px-2.5",
                      params.instrument === inst.toLowerCase() ? "badge-purple" : "badge-gray hover:bg-gray-200"
                    )}>
                    {inst}
                  </button>
                ))}
              </div>
            </div>
            {/* Genre */}
            <div>
              <label className="label">Thể loại</label>
              <div className="flex flex-wrap gap-2 mt-1">
                {GENRES.map((g) => (
                  <button key={g}
                    onClick={() => update({ genre: params.genre === g.toLowerCase() ? undefined : g.toLowerCase() })}
                    className={cn("badge cursor-pointer text-xs py-1 px-2.5",
                      params.genre === g.toLowerCase() ? "badge-purple" : "badge-gray hover:bg-gray-200"
                    )}>
                    {g}
                  </button>
                ))}
              </div>
            </div>
            {/* Difficulty */}
            <div>
              <label className="label">Độ khó</label>
              <div className="flex flex-wrap gap-2 mt-1">
                {DIFFICULTIES.map((d) => (
                  <button key={d.value}
                    onClick={() => update({ difficulty: params.difficulty === d.value ? undefined : d.value })}
                    className={cn("badge cursor-pointer text-xs py-1 px-2.5",
                      params.difficulty === d.value ? "badge-purple" : "badge-gray hover:bg-gray-200"
                    )}>
                    {d.label}
                  </button>
                ))}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Active filters chips */}
      {hasFilters && (
        <div className="flex flex-wrap gap-2 mb-4">
          {params.instrument && (
            <span className="flex items-center gap-1 badge badge-purple">
              {params.instrument}
              <button onClick={() => update({ instrument: undefined })}><X className="h-3 w-3" /></button>
            </span>
          )}
          {params.genre && (
            <span className="flex items-center gap-1 badge badge-purple">
              {params.genre}
              <button onClick={() => update({ genre: undefined })}><X className="h-3 w-3" /></button>
            </span>
          )}
          {params.difficulty && (
            <span className="flex items-center gap-1 badge badge-purple">
              {DIFFICULTIES.find(d => d.value === params.difficulty)?.label}
              <button onClick={() => update({ difficulty: undefined })}><X className="h-3 w-3" /></button>
            </span>
          )}
        </div>
      )}

      {/* Products grid */}
      {isLoading ? (
        <PageSpinner />
      ) : isError ? (
        <EmptyState title="Không thể tải danh sách" description="Vui lòng thử lại sau." />
      ) : data?.items.length === 0 ? (
        <EmptyState
          title="Không tìm thấy bản nhạc nào"
          description="Thử thay đổi từ khóa hoặc bộ lọc."
          action={<button onClick={() => setParams({ page: 0, size: 20 })} className="btn-outline">Xóa tất cả bộ lọc</button>}
        />
      ) : (
        <>
          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
            {data!.items.map((product) => (
              <ProductCard key={product.id} product={product} />
            ))}
          </div>

          {/* Pagination */}
          {data!.totalPages > 1 && (
            <div className="mt-10 flex items-center justify-center gap-2">
              <button
                onClick={() => setParams((p) => ({ ...p, page: (p.page ?? 0) - 1 }))}
                disabled={(params.page ?? 0) === 0}
                className="btn-outline px-4"
              >
                ← Trước
              </button>
              <span className="text-sm text-gray-500">
                Trang {(params.page ?? 0) + 1} / {data!.totalPages}
              </span>
              <button
                onClick={() => setParams((p) => ({ ...p, page: (p.page ?? 0) + 1 }))}
                disabled={(params.page ?? 0) >= data!.totalPages - 1}
                className="btn-outline px-4"
              >
                Tiếp →
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
