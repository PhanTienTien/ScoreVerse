"use client";

import { useEffect } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Heart, Trash2, ShoppingCart } from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { wishlistApi } from "@/lib/api-client";
import { useCartStore } from "@/store/cart";
import { formatPrice, formatDate } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";
import { EmptyState } from "@/components/ui/empty-state";

export default function WishlistPage() {
  const router = useRouter();
  const { isAuthenticated, isLoading: authLoading } = useAuthStore();
  const addItem = useCartStore((s) => s.addItem);
  const qc = useQueryClient();

  useEffect(() => {
    if (!authLoading && !isAuthenticated) router.replace("/auth/login");
  }, [isAuthenticated, authLoading, router]);

  const { data: items, isLoading } = useQuery({
    queryKey: ["wishlist"],
    queryFn: wishlistApi.list,
    enabled: isAuthenticated,
  });

  const removeMut = useMutation({
    mutationFn: (variantId: string) => wishlistApi.remove(variantId),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["wishlist"] }),
  });

  if (authLoading || isLoading) return <PageSpinner />;

  return (
    <div className="mx-auto max-w-3xl px-4 py-8 sm:px-6">
      <div className="flex items-center gap-2 mb-8">
        <Heart className="h-6 w-6 text-red-500" />
        <h1 className="text-2xl font-bold text-gray-900">Yêu thích</h1>
      </div>

      {(!items || items.length === 0) ? (
        <EmptyState
          icon={<Heart className="h-16 w-16" />}
          title="Danh sách yêu thích trống"
          description="Lưu bản nhạc yêu thích để xem lại sau."
          action={<Link href="/catalog" className="btn-primary">Khám phá catalog</Link>}
        />
      ) : (
        <div className="space-y-3">
          {items.map((item) => (
            <div key={item.variantId} className="card p-4 flex items-center gap-4">
              <div className="flex-1 min-w-0">
                <Link
                  href={`/products/${item.productSlug}`}
                  className="font-medium text-gray-900 hover:text-brand-700 truncate block"
                >
                  {item.productTitle}
                </Link>
                <p className="text-sm text-gray-500 truncate">{item.variantTitle}</p>
                <div className="flex items-center gap-3 mt-1">
                  <span className="text-sm font-bold text-brand-700">{formatPrice(item.priceAmount)}</span>
                  <span className="text-xs text-gray-400">Thêm ngày {formatDate(item.addedAt)}</span>
                </div>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                <button
                  onClick={() => addItem(item.variantId, 1)}
                  className="btn-outline text-sm gap-1.5 py-1.5"
                  title="Thêm vào giỏ hàng"
                >
                  <ShoppingCart className="h-4 w-4" />
                </button>
                <button
                  onClick={() => removeMut.mutate(item.variantId)}
                  className="p-2 text-gray-400 hover:text-red-500 transition-colors"
                  title="Xóa khỏi yêu thích"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
