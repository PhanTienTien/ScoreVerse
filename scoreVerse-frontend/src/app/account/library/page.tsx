"use client";

import { useEffect, useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import {
  Download, Library, Search, Music, Filter, X, Tag,
} from "lucide-react";
import Link from "next/link";
import { useAuthStore } from "@/store/auth";
import { tokenStorage, commerceApi } from "@/lib/api-client";
import { formatDate, formatPrice, difficultyLabel } from "@/lib/utils";
import { PageSpinner, Spinner } from "@/components/ui/spinner";
import { EmptyState } from "@/components/ui/empty-state";
import type { OrderItem } from "@/lib/types";

// ─── Price range filter options ───────────────────────────────────────────────

const PRICE_RANGES = [
  { label: "Tất cả mức giá", min: 0, max: Infinity },
  { label: "Dưới 50.000₫",   min: 0,      max: 50_000  },
  { label: "50k – 200k",     min: 50_000,  max: 200_000 },
  { label: "Trên 200.000₫",  min: 200_000, max: Infinity },
];

// ─── Flat item enriched with order context ────────────────────────────────────

type LibraryItem = OrderItem & { orderNumber: string; paidAt: string | null };

// ─── Page ─────────────────────────────────────────────────────────────────────

export default function LibraryPage() {
  const router = useRouter();
  const { isAuthenticated, isLoading: authLoading } = useAuthStore();

  useEffect(() => {
    if (!authLoading && !isAuthenticated) router.replace("/auth/login");
  }, [isAuthenticated, authLoading, router]);

  const [search, setSearch]         = useState("");
  const [instrument, setInstrument] = useState("");
  const [priceIdx, setPriceIdx]     = useState(0);

  // Step 1: paid purchase orders list
  const { data: orders, isLoading: ordersLoading } = useQuery({
    queryKey: ["library-orders"],
    queryFn: async () => {
      const all = await commerceApi.listOrders();
      return all.filter(o => o.status === "PAID" && o.orderType === "PURCHASE");
    },
    enabled: isAuthenticated,
  });

  // Step 2: fetch all order details, flatten into item list
  const orderIds = orders?.map(o => o.id).join(",") ?? "";
  const { data: allItems, isLoading: itemsLoading } = useQuery({
    queryKey: ["library-items", orderIds],
    queryFn: async () => {
      if (!orders?.length) return [];
      const details = await Promise.all(orders.map(o => commerceApi.getOrder(o.id)));
      return details.flatMap((detail, i) =>
        detail.items.map(item => ({
          ...item,
          orderNumber: orders[i].orderNumber,
          paidAt: orders[i].paidAt,
        } as LibraryItem))
      );
    },
    enabled: !!orders?.length,
  });

  // Unique instruments for dropdown
  const instruments = useMemo(
    () => [...new Set((allItems ?? []).map(i => i.instrument).filter(Boolean) as string[])].sort(),
    [allItems]
  );

  // Client-side filter
  const range = PRICE_RANGES[priceIdx];
  const filteredItems = useMemo(() => {
    const q = search.trim().toLowerCase();
    return (allItems ?? []).filter(item => {
      const matchSearch = !q
        || item.productTitle?.toLowerCase().includes(q)
        || item.variantTitle?.toLowerCase().includes(q)
        || item.instrument?.toLowerCase().includes(q);
      const matchInstrument = !instrument || item.instrument === instrument;
      const matchPrice = item.unitPrice >= range.min && item.unitPrice < range.max;
      return matchSearch && matchInstrument && matchPrice;
    });
  }, [allItems, search, instrument, range]);

  const hasFilters = !!(search || instrument || priceIdx > 0);
  const clearFilters = () => { setSearch(""); setInstrument(""); setPriceIdx(0); };

  if (authLoading || ordersLoading) return <PageSpinner />;

  if (!orders?.length) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
        <h1 className="text-2xl font-bold text-gray-900 mb-8">Thư viện của tôi</h1>
        <EmptyState
          icon={<Library className="h-16 w-16" />}
          title="Thư viện trống"
          description="Mua bản nhạc để xem tại đây và tải xuống bất cứ lúc nào."
          action={<Link href="/catalog" className="btn-primary">Khám phá catalog</Link>}
        />
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
      {/* Header */}
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Thư viện của tôi</h1>
        <p className="text-sm text-gray-500 mt-1">
          {allItems?.length ?? "..."} bản nhạc đã mua
        </p>
      </div>

      {/* Search & Filters */}
      <div className="card p-4 mb-6 space-y-3">
        {/* Search box */}
        <div className="relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-gray-400 pointer-events-none" />
          <input
            className="input pl-9 w-full"
            placeholder="Tìm theo tên bản nhạc, nhạc cụ..."
            value={search}
            onChange={e => setSearch(e.target.value)}
          />
          {search && (
            <button
              onClick={() => setSearch("")}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>

        {/* Instrument + Price filters */}
        <div className="flex flex-wrap gap-3 items-center">
          <select
            className="input text-sm flex-1 min-w-[150px]"
            value={instrument}
            onChange={e => setInstrument(e.target.value)}
          >
            <option value="">Tất cả nhạc cụ</option>
            {instruments.map(ins => (
              <option key={ins} value={ins}>{ins}</option>
            ))}
          </select>

          <select
            className="input text-sm flex-1 min-w-[170px]"
            value={priceIdx}
            onChange={e => setPriceIdx(Number(e.target.value))}
          >
            {PRICE_RANGES.map((r, i) => (
              <option key={i} value={i}>{r.label}</option>
            ))}
          </select>

          {hasFilters && (
            <button onClick={clearFilters} className="btn-outline text-sm gap-1.5 shrink-0">
              <X className="h-3.5 w-3.5" /> Xóa lọc
            </button>
          )}
        </div>
      </div>

      {/* Results */}
      {itemsLoading ? (
        <div className="flex justify-center py-12">
          <Spinner className="h-8 w-8" />
        </div>
      ) : filteredItems.length === 0 ? (
        <div className="text-center py-12 text-gray-400">
          <Filter className="h-8 w-8 mx-auto mb-3 opacity-40" />
          <p className="text-sm">Không tìm thấy bản nhạc phù hợp.</p>
          {hasFilters && (
            <button onClick={clearFilters} className="mt-3 text-brand-600 text-sm hover:underline">
              Xóa bộ lọc
            </button>
          )}
        </div>
      ) : (
        <div className="space-y-3">
          {filteredItems.map(item => (
            <LibraryItemCard key={item.id} item={item} />
          ))}
        </div>
      )}
    </div>
  );
}

// ─── Item card ────────────────────────────────────────────────────────────────

function LibraryItemCard({ item }: { item: LibraryItem }) {
  return (
    <div className="card p-5 flex flex-col sm:flex-row sm:items-center gap-4 hover:shadow-sm transition-shadow">
      {/* Icon */}
      <div className="flex-shrink-0 flex h-12 w-12 items-center justify-center rounded-xl bg-brand-50 border border-brand-100">
        <Music className="h-6 w-6 text-brand-500" />
      </div>

      {/* Main info */}
      <div className="flex-1 min-w-0">
        <div className="flex items-start gap-2 flex-wrap">
          <p className="font-semibold text-gray-900 truncate">{item.productTitle}</p>
        </div>
        <p className="text-sm text-gray-500 truncate mt-0.5">{item.variantTitle}</p>

        {/* Tags row */}
        <div className="flex flex-wrap gap-x-3 gap-y-1 mt-2">
          {item.instrument && (
            <span className="inline-flex items-center gap-1 text-xs text-gray-500">
              <Tag className="h-3 w-3" /> {item.instrument}
            </span>
          )}
          {item.genre && (
            <span className="text-xs text-gray-400">{item.genre}</span>
          )}
          {item.difficulty && (
            <span className="text-xs text-gray-400">{difficultyLabel(item.difficulty)}</span>
          )}
        </div>

        {/* Price + date */}
        <div className="flex flex-wrap gap-x-4 gap-y-0.5 mt-1.5 text-xs text-gray-400">
          <span className="font-medium text-brand-700">
            {formatPrice(item.unitPrice, "VND")}
          </span>
          {item.paidAt && <span>Mua ngày {formatDate(item.paidAt)}</span>}
          <span className="font-mono text-gray-300">{item.orderNumber}</span>
        </div>
      </div>

      {/* Download */}
      <DownloadButton variantId={item.variantId} label={item.productTitle} />
    </div>
  );
}

// ─── Download button ──────────────────────────────────────────────────────────

function DownloadButton({ variantId, label }: { variantId: string; label: string }) {
  const [downloading, setDownloading] = useState(false);

  const handleDownload = async () => {
    const token = tokenStorage.getAccess();
    if (!token) return;
    setDownloading(true);
    try {
      const res = await fetch(
        `${process.env.NEXT_PUBLIC_API_BASE_URL}/api/v1/media/variant/${variantId}/download`,
        { headers: { Authorization: `Bearer ${token}` } }
      );
      if (!res.ok) { alert("Không thể tải file."); return; }
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `${label}.pdf`;
      a.click();
      URL.revokeObjectURL(url);
    } finally {
      setDownloading(false);
    }
  };

  return (
    <button
      onClick={handleDownload}
      disabled={downloading}
      className="btn-outline text-sm gap-2 py-2 px-4 shrink-0"
    >
      {downloading ? <Spinner className="h-4 w-4" /> : <Download className="h-4 w-4" />}
      Tải PDF
    </button>
  );
}
