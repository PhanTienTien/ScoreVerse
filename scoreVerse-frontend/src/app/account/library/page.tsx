"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { Download, Library } from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { tokenStorage, commerceApi } from "@/lib/api-client";
import { formatDate } from "@/lib/utils";
import { PageSpinner, Spinner } from "@/components/ui/spinner";
import { EmptyState } from "@/components/ui/empty-state";
import Link from "next/link";

export default function LibraryPage() {
  const router = useRouter();
  const { isAuthenticated, isLoading: authLoading } = useAuthStore();

  useEffect(() => {
    if (!authLoading && !isAuthenticated) router.replace("/auth/login");
  }, [isAuthenticated, authLoading, router]);

  const { data: orders, isLoading } = useQuery({
    queryKey: ["library-orders"],
    queryFn: commerceApi.listOrders,
    enabled: isAuthenticated,
  });

  if (authLoading || isLoading) return <PageSpinner />;

  const paidOrders = orders?.filter(o => o.status === "PAID" && o.orderType === "PURCHASE") ?? [];

  return (
    <div className="mx-auto max-w-4xl px-4 py-8 sm:px-6">
      <div className="mb-8">
        <h1 className="text-2xl font-bold text-gray-900">Thư viện của tôi</h1>
        <p className="text-sm text-gray-500 mt-1">Các bản nhạc bạn đã mua</p>
      </div>

      {paidOrders.length === 0 ? (
        <EmptyState
          icon={<Library className="h-16 w-16" />}
          title="Thư viện trống"
          description="Mua bản nhạc để xem tại đây và tải xuống bất cứ lúc nào."
          action={<Link href="/catalog" className="btn-primary">Khám phá catalog</Link>}
        />
      ) : (
        <div className="space-y-3">
          {paidOrders.map(order => (
            <LibraryOrderCard key={order.id} orderId={order.id} orderNumber={order.orderNumber} paidAt={order.paidAt} />
          ))}
        </div>
      )}
    </div>
  );
}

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
    <button onClick={handleDownload} disabled={downloading}
      className="btn-outline text-xs gap-1.5 py-1.5">
      {downloading ? <Spinner className="h-3.5 w-3.5" /> : <Download className="h-3.5 w-3.5" />}
      PDF
    </button>
  );
}

function LibraryOrderCard({ orderId, orderNumber, paidAt }: { orderId: string; orderNumber: string; paidAt: string | null }) {
  const { data: order } = useQuery({
    queryKey: ["order", orderId],
    queryFn: () => commerceApi.getOrder(orderId),
  });

  if (!order) return null;

  return (
    <div className="card p-5">
      <div className="mb-4">
        <p className="text-xs text-gray-400 font-mono">{orderNumber}</p>
        {paidAt && <p className="text-xs text-gray-400">Mua ngày {formatDate(paidAt)}</p>}
      </div>
      <div className="space-y-3">
        {order.items.map((item) => (
          <div key={item.id} className="flex items-center justify-between rounded-lg bg-gray-50 p-3">
            <div className="min-w-0 mr-3">
              <p className="text-sm font-medium text-gray-900 truncate">{item.productTitle}</p>
              <p className="text-xs text-gray-500 truncate">{item.variantTitle}</p>
            </div>
            <DownloadButton variantId={item.variantId} label={item.productTitle} />
          </div>
        ))}
      </div>
    </div>
  );
}
