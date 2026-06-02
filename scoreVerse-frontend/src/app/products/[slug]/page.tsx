"use client";

import { use, useState, useEffect } from "react";
import { useQuery } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { ShoppingCart, Download, Music, Tag, ChevronDown, ChevronUp, Crown } from "lucide-react";
import { catalogApi, subscriptionApi, mediaUrl } from "@/lib/api-client";
import { useCartStore } from "@/store/cart";
import { useAuthStore } from "@/store/auth";
import { formatPrice, difficultyLabel } from "@/lib/utils";
import type { Variant } from "@/lib/types";
import { PageSpinner } from "@/components/ui/spinner";
import { AudioPreviewPlayer } from "@/components/product/audio-preview-player";
import { PdfPreviewViewer } from "@/components/product/pdf-preview-viewer";
import { ApiClientError } from "@/lib/api-client";

interface Props {
  params: Promise<{ slug: string }>;
}

export default function ProductDetailPage({ params }: Props) {
  const { slug } = use(params);
  const router = useRouter();
  const { isAuthenticated } = useAuthStore();
  const { addItem } = useCartStore();

  const { data: product, isLoading } = useQuery({
    queryKey: ["product", slug],
    queryFn: () => catalogApi.getProduct(slug),
  });

  // Fire-and-forget view tracking
  useEffect(() => { catalogApi.recordView(slug); }, [slug]);

  const { data: subscription } = useQuery({
    queryKey: ["my-subscription"],
    queryFn: subscriptionApi.mySubscription,
    enabled: isAuthenticated,
    retry: false,
  });

  const [selectedVariant, setSelectedVariant] = useState<Variant | null>(null);
  const [addingToCart, setAddingToCart] = useState(false);
  const [cartMsg, setCartMsg] = useState("");
  const [descExpanded, setDescExpanded] = useState(false);

  const variant = selectedVariant ?? product?.variants[0] ?? null;

  const audioPreview = variant?.mediaAssets?.find(a => a.mediaType === "AUDIO_PREVIEW" && a.processingStatus === "READY");
  const audioFull = variant?.mediaAssets?.find(a => a.mediaType === "AUDIO_FULL" && a.processingStatus === "READY");
  const pdfPreviews = (variant?.mediaAssets?.filter(a => a.mediaType === "PDF_PREVIEW_PAGE" && a.processingStatus === "READY") ?? [])
    .sort((a, b) => ((a.previewConfig?.pageNumber as number) ?? 0) - ((b.previewConfig?.pageNumber as number) ?? 0));

  const hasPro = subscription?.status === "ACTIVE" || subscription?.status === "CANCELLED";

  const handleAddToCart = async () => {
    if (!isAuthenticated) { router.push("/auth/login"); return; }
    if (!variant) return;
    setAddingToCart(true);
    setCartMsg("");
    try {
      await addItem(variant.id, 1);
      setCartMsg("✓ Đã thêm vào giỏ hàng");
      setTimeout(() => setCartMsg(""), 3000);
    } catch (err) {
      setCartMsg(err instanceof ApiClientError ? err.message : "Có lỗi xảy ra");
    } finally {
      setAddingToCart(false);
    }
  };

  if (isLoading) return <PageSpinner />;
  if (!product) return <div className="text-center py-20 text-gray-500">Không tìm thấy bản nhạc.</div>;

  const longDesc = (product.description ?? "").length > 200;

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="grid grid-cols-1 gap-10 lg:grid-cols-3">
        {/* Left: Media preview */}
        <div className="lg:col-span-2 space-y-6">
          {/* Full audio — Pro only */}
          {audioFull && hasPro && (
            <div className="card p-5 border-brand-200 bg-brand-50/30">
              <div className="flex items-center gap-2 mb-3">
                <Crown className="h-4 w-4 text-brand-600" />
                <h3 className="text-sm font-medium text-brand-700">Audio đầy đủ (Pro)</h3>
              </div>
              <AudioPreviewPlayer src={mediaUrl.stream(audioFull.id)} title={product.title} label="Đầy đủ (Pro)" />
            </div>
          )}

          {/* Full audio — teaser for non-Pro */}
          {audioFull && !hasPro && (
            <div className="card p-5 border-dashed border-brand-200">
              <div className="flex items-center gap-3">
                <Crown className="h-5 w-5 text-brand-400 shrink-0" />
                <div>
                  <p className="text-sm font-medium text-gray-700">Bản này có audio đầy đủ</p>
                  <p className="text-xs text-gray-500 mt-0.5">
                    Đăng ký{" "}
                    <a href="/subscription" className="text-brand-600 hover:underline font-medium">
                      gói Pro
                    </a>{" "}
                    để nghe không giới hạn
                  </p>
                </div>
              </div>
            </div>
          )}

          {/* Audio preview */}
          {audioPreview?.publicUrl && (
            <div className="card p-5">
              <h3 className="text-sm font-medium text-gray-500 mb-3">Preview audio (1/3 bản)</h3>
              <AudioPreviewPlayer src={audioPreview.publicUrl} title={product.title} />
            </div>
          )}

          {/* PDF preview */}
          {pdfPreviews.length > 0 && (
            <div className="card p-5">
              <h3 className="text-sm font-medium text-gray-500 mb-3">Preview bản nhạc</h3>
              <PdfPreviewViewer pages={pdfPreviews} />
            </div>
          )}

          {/* Description */}
          {product.description && (
            <div className="card p-5">
              <h3 className="font-semibold text-gray-900 mb-2">Mô tả</h3>
              <div className={`text-sm text-gray-600 leading-relaxed ${!descExpanded && longDesc ? "line-clamp-4" : ""}`}>
                {product.description}
              </div>
              {longDesc && (
                <button onClick={() => setDescExpanded(e => !e)}
                  className="mt-2 flex items-center gap-1 text-sm text-brand-700 hover:text-brand-800 font-medium">
                  {descExpanded ? <><ChevronUp className="h-4 w-4" />Thu gọn</> : <><ChevronDown className="h-4 w-4" />Xem thêm</>}
                </button>
              )}
            </div>
          )}
        </div>

        {/* Right: Purchase panel */}
        <div className="space-y-4">
          <div className="card p-6 sticky top-20">
            {/* Product title */}
            <div className="flex items-start gap-2 mb-1">
              <Music className="h-5 w-5 text-brand-600 mt-0.5 shrink-0" />
              <h1 className="text-xl font-bold text-gray-900">{product.title}</h1>
            </div>

            {/* Tags */}
            {product.tags.length > 0 && (
              <div className="flex flex-wrap gap-1 mb-4 mt-2">
                {product.tags.map(tag => (
                  <span key={tag} className="flex items-center gap-1 badge badge-purple text-xs">
                    <Tag className="h-3 w-3" />{tag}
                  </span>
                ))}
              </div>
            )}

            {/* Variant selector */}
            {product.variants.length > 1 && (
              <div className="mb-4">
                <label className="label">Chọn phiên bản</label>
                <div className="space-y-2">
                  {product.variants.map((v) => (
                    <button key={v.id}
                      onClick={() => setSelectedVariant(v)}
                      className={`w-full text-left rounded-lg border p-3 text-sm transition-all ${variant?.id === v.id ? "border-brand-500 bg-brand-50 text-brand-800" : "border-gray-200 hover:border-gray-300"}`}>
                      <div className="font-medium">{v.title}</div>
                      <div className="text-xs text-gray-500 mt-0.5">
                        {[v.instrument, v.difficulty && difficultyLabel(v.difficulty), v.musicalKey].filter(Boolean).join(" · ")}
                      </div>
                      <div className="mt-1 font-bold text-brand-700">
                        {formatPrice(v.priceAmount, v.currency)}
                      </div>
                    </button>
                  ))}
                </div>
              </div>
            )}

            {/* Price */}
            {variant && (
              <div className="mb-5">
                <div className="text-3xl font-bold text-brand-700">
                  {formatPrice(variant.priceAmount, variant.currency)}
                </div>
                <p className="text-xs text-gray-400 mt-0.5">Sở hữu vĩnh viễn, không hết hạn</p>
              </div>
            )}

            {/* Variant details */}
            {variant && (
              <div className="grid grid-cols-2 gap-2 mb-5 text-xs text-gray-500">
                {variant.instrument && <div><span className="font-medium text-gray-700">Nhạc cụ:</span> {variant.instrument}</div>}
                {variant.genre && <div><span className="font-medium text-gray-700">Thể loại:</span> {variant.genre}</div>}
                {variant.difficulty && <div><span className="font-medium text-gray-700">Độ khó:</span> {difficultyLabel(variant.difficulty)}</div>}
                {variant.musicalKey && <div><span className="font-medium text-gray-700">Giọng:</span> {variant.musicalKey}</div>}
              </div>
            )}

            {/* CTA */}
            <button
              onClick={handleAddToCart}
              disabled={addingToCart || !variant}
              className="btn-primary w-full py-3"
            >
              <ShoppingCart className="h-4 w-4" />
              {addingToCart ? "Đang thêm..." : "Thêm vào giỏ hàng"}
            </button>

            {cartMsg && (
              <p className={`mt-2 text-center text-sm ${cartMsg.startsWith("✓") ? "text-green-600" : "text-red-500"}`}>
                {cartMsg}
              </p>
            )}

            {/* What you get */}
            <div className="mt-5 rounded-lg bg-gray-50 p-4 text-xs text-gray-500 space-y-1.5">
              <div className="flex items-center gap-2">
                <Download className="h-3.5 w-3.5 text-brand-500" />
                PDF đầy đủ, tải về không giới hạn
              </div>
              <div className="flex items-center gap-2">
                <Music className="h-3.5 w-3.5 text-brand-500" />
                Nghe audio đầy đủ (nếu có)
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
