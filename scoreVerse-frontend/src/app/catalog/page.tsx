"use client";

import { useState, useCallback, useEffect } from "react";
import { useQuery } from "@tanstack/react-query";
import { Search, SlidersHorizontal, X, ChevronLeft, ChevronRight } from "lucide-react";
import { catalogApi, type ProductSearchParams } from "@/lib/api-client";
import { useDebounce } from "@/lib/use-debounce";
import { ProductCard } from "@/components/catalog/product-card";
import { PageSpinner } from "@/components/ui/spinner";
import { EmptyState } from "@/components/ui/empty-state";
import { cn } from "@/lib/utils";

function Pagination({ currentPage, totalPages, onPageChange }: {
  currentPage: number; totalPages: number; onPageChange: (p: number) => void;
}) {
  const getPages = () => {
    const delta = 2;
    const pages: (number | "...")[] = [];
    const left = Math.max(0, currentPage - delta);
    const right = Math.min(totalPages - 1, currentPage + delta);
    if (left > 0) { pages.push(0); if (left > 1) pages.push("..."); }
    for (let i = left; i <= right; i++) pages.push(i);
    if (right < totalPages - 1) { if (right < totalPages - 2) pages.push("..."); pages.push(totalPages - 1); }
    return pages;
  };

  return (
    <div className="mt-10 flex items-center justify-center gap-1.5">
      <button onClick={() => onPageChange(currentPage - 1)} disabled={currentPage === 0}
        className="btn-outline p-2 disabled:opacity-40">
        <ChevronLeft className="h-4 w-4" />
      </button>
      {getPages().map((p, i) =>
        p === "..." ? (
          <span key={`ellipsis-${i}`} className="px-2 text-gray-400 text-sm">…</span>
        ) : (
          <button key={p} onClick={() => onPageChange(p as number)}
            className={cn("min-w-[36px] h-9 rounded-lg text-sm font-medium transition-colors",
              p === currentPage
                ? "bg-brand-600 text-white"
                : "border border-gray-200 bg-white text-gray-700 hover:border-brand-400 hover:text-brand-700"
            )}>
            {(p as number) + 1}
          </button>
        )
      )}
      <button onClick={() => onPageChange(currentPage + 1)} disabled={currentPage >= totalPages - 1}
        className="btn-outline p-2 disabled:opacity-40">
        <ChevronRight className="h-4 w-4" />
      </button>
    </div>
  );
}

const INSTRUMENTS = ["Piano", "Guitar", "Violin", "Flute", "Cello", "Viola", "Trumpet", "Drum"];
const GENRES = ["Classical", "Pop", "Jazz", "Folk", "Electronic", "Ballad"];
const DIFFICULTIES = [
  { value: "beginner", label: "Mới học" },
  { value: "intermediate", label: "Trung cấp" },
  { value: "advanced", label: "Nâng cao" },
];
const LITURGICAL_POSITIONS = ["Nhập lễ", "Dâng lễ", "Hiệp lễ", "Kết lễ", "Khác"];

export default function CatalogPage() {
  const [params, setParams] = useState<ProductSearchParams>({ page: 0, size: 10 });
  const [filtersOpen, setFiltersOpen] = useState(false);
  const [inputQ, setInputQ] = useState("");
  const debouncedQ = useDebounce(inputQ, 350);

  // Sync debounced text into params
  useEffect(() => {
    setParams((p) => ({ ...p, q: debouncedQ || undefined, page: 0 }));
  }, [debouncedQ]);

  const { data, isLoading, isError } = useQuery({
    queryKey: ["products", params],
    queryFn: () => catalogApi.listProducts(params),
  });

  const update = useCallback((patch: Partial<ProductSearchParams>) => {
    setParams((p) => ({ ...p, ...patch, page: 0 }));
  }, []);

  const clearFilters = () => {
    setInputQ("");
    setParams({ page: 0, size: 10 });
  };

  const hasFilters = !!(params.instrument || params.genre || params.difficulty || params.key || params.tag || params.liturgicalPosition || inputQ);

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
            className="input pl-9 pr-9"
            placeholder="Tìm bản nhạc, nhạc cụ, thể loại..."
            value={inputQ}
            onChange={(e) => setInputQ(e.target.value)}
          />
          {inputQ && inputQ !== debouncedQ ? (
            <span className="absolute right-3 top-1/2 -translate-y-1/2 h-4 w-4 rounded-full border-2 border-gray-300 border-t-brand-500 animate-spin pointer-events-none" />
          ) : inputQ ? (
            <button onClick={() => { setInputQ(""); }}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600">
              <X className="h-4 w-4" />
            </button>
          ) : null}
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
          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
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
            {/* Liturgical Position */}
            <div>
              <label className="label">Vị trí Phụng vụ</label>
              <div className="flex flex-wrap gap-2 mt-1">
                {LITURGICAL_POSITIONS.map((pos) => (
                  <button key={pos}
                    onClick={() => update({ liturgicalPosition: params.liturgicalPosition === pos ? undefined : pos })}
                    className={cn("badge cursor-pointer text-xs py-1 px-2.5",
                      params.liturgicalPosition === pos ? "badge-purple" : "badge-gray hover:bg-gray-200"
                    )}>
                    {pos}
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
          {params.liturgicalPosition && (
            <span className="flex items-center gap-1 badge badge-purple">
              {params.liturgicalPosition}
              <button onClick={() => update({ liturgicalPosition: undefined })}><X className="h-3 w-3" /></button>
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
            <Pagination
              currentPage={params.page ?? 0}
              totalPages={data!.totalPages}
              onPageChange={(p) => setParams((prev) => ({ ...prev, page: p }))}
            />
          )}
        </>
      )}
    </div>
  );
}
