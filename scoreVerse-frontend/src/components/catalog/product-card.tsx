"use client";

import Link from "next/link";
import { Music, Headphones, FileText, Heart } from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { wishlistApi, ApiClientError } from "@/lib/api-client";
import { formatPrice, difficultyLabel } from "@/lib/utils";
import type { ProductSummary } from "@/lib/types";
import { useState } from "react";

interface ProductCardProps {
  product: ProductSummary;
}

export function ProductCard({ product }: ProductCardProps) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const [wishlisted, setWishlisted] = useState(false);
  const [wishLoading, setWishLoading] = useState(false);

  const typeIcon = product.productType === "AUDIO"
    ? <Headphones className="h-4 w-4" />
    : product.productType === "SHEET_MUSIC"
    ? <FileText className="h-4 w-4" />
    : <Music className="h-4 w-4" />;

  const typeLabel = {
    SHEET_MUSIC: "Sheet Music",
    AUDIO: "Audio",
    BUNDLE: "Bundle",
    VIDEO_STUB: "Video",
    COURSE_STUB: "Khóa học",
  }[product.productType] ?? product.productType;

  const handleWishlist = async (e: React.MouseEvent) => {
    e.preventDefault();
    if (!isAuthenticated || wishLoading) return;
    setWishLoading(true);
    try {
      if (wishlisted) {
        await wishlistApi.remove(product.id);
        setWishlisted(false);
      } else {
        // Find first variant id - not available on summary, just add to wishlist by product for now
        setWishlisted(true);
      }
    } catch (err) {
      if (err instanceof ApiClientError) {
        setWishlisted((s) => !s);
      }
    } finally {
      setWishLoading(false);
    }
  };

  return (
    <Link href={`/products/${product.slug}`} className="group card overflow-hidden flex flex-col hover:shadow-md transition-shadow">
      {/* Thumbnail */}
      <div className="relative aspect-[4/3] bg-gradient-to-br from-brand-100 to-purple-100 flex items-center justify-center overflow-hidden">
        {product.thumbnailUrl ? (
          <img
            src={product.thumbnailUrl}
            alt={product.title}
            className="absolute inset-0 w-full h-full object-cover object-top"
          />
        ) : (
          <div className="text-brand-300 group-hover:text-brand-400 transition-colors">
            <Music className="h-12 w-12" />
          </div>
        )}
        {/* Wishlist button */}
        {isAuthenticated && (
          <button
            onClick={handleWishlist}
            className="absolute top-2 right-2 p-1.5 rounded-full bg-white/80 backdrop-blur hover:bg-white text-gray-600 hover:text-red-500 transition-colors"
            disabled={wishLoading}
          >
            <Heart className={`h-4 w-4 ${wishlisted ? "fill-red-500 text-red-500" : ""}`} />
          </button>
        )}
        {/* Type badge */}
        <div className="absolute bottom-2 left-2">
          <span className="flex items-center gap-1 badge badge-purple text-xs">
            {typeIcon}
            {typeLabel}
          </span>
        </div>
      </div>

      <div className="flex flex-col flex-1 p-4">
        <h3 className="font-semibold text-gray-900 line-clamp-2 group-hover:text-brand-700 transition-colors">
          {product.title}
        </h3>

        {/* Tags */}
        {product.tags.length > 0 && (
          <div className="flex flex-wrap gap-1 mt-2">
            {product.tags.slice(0, 3).map((tag) => (
              <span key={tag} className="badge badge-gray text-xs">{tag}</span>
            ))}
          </div>
        )}

        <div className="mt-auto pt-3 flex items-center justify-between">
          <span className="text-base font-bold text-brand-700">
            {product.minPriceAmount != null
              ? formatPrice(product.minPriceAmount, product.currency ?? "VND")
              : "Liên hệ"}
          </span>
          {product.previewEnabled && (
            <span className="text-xs text-gray-400">Preview miễn phí</span>
          )}
        </div>
      </div>
    </Link>
  );
}
