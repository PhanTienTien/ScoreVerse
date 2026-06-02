"use client";

import { useState, useRef } from "react";
import { useParams } from "next/navigation";
import Link from "next/link";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import {
  ArrowLeft, Eye, EyeOff, Plus, Upload, Pencil, Check, X,
  FileText, Music, Image, RefreshCw,
} from "lucide-react";
import { adminApi } from "@/lib/api-client";
import { formatPrice, formatDateTime, difficultyLabel } from "@/lib/utils";
import { PageSpinner, Spinner } from "@/components/ui/spinner";
import { cn } from "@/lib/utils";
import type { MediaAsset, Variant } from "@/lib/types";

const DIFFICULTIES = [
  { value: "", label: "—" },
  { value: "beginner", label: "Mới học" },
  { value: "intermediate", label: "Trung cấp" },
  { value: "advanced", label: "Nâng cao" },
  { value: "expert", label: "Chuyên gia" },
];

const MEDIA_TYPE_LABELS: Record<string, string> = {
  PDF_ORIGINAL: "PDF bản gốc",
  PDF_PREVIEW_PAGE: "PDF preview (tự động)",
  AUDIO_FULL: "Audio đầy đủ",
  AUDIO_PREVIEW: "Audio preview",
  THUMBNAIL: "Ảnh bìa",
  IMAGE_PREVIEW: "Ảnh preview",
};

function statusBadge(status: string) {
  if (status === "PUBLISHED") return <span className="badge badge-green">Đã xuất bản</span>;
  if (status === "ARCHIVED") return <span className="badge badge-gray">Lưu trữ</span>;
  return <span className="badge badge-yellow">Nháp</span>;
}

// ── Main Page ─────────────────────────────────────────────────────────────────

export default function AdminProductDetailPage() {
  const { id } = useParams<{ id: string }>();
  const qc = useQueryClient();

  const { data: product, isLoading, isError } = useQuery({
    queryKey: ["admin-product", id],
    queryFn: () => adminApi.getProduct(id),
  });

  const updateMut = useMutation({
    mutationFn: (data: Parameters<typeof adminApi.updateProduct>[1]) =>
      adminApi.updateProduct(id, data),
    onSuccess: (p) => qc.setQueryData(["admin-product", id], p),
  });

  const publishMut = useMutation({
    mutationFn: () => adminApi.publishProduct(id),
    onSuccess: (p) => qc.setQueryData(["admin-product", id], p),
  });

  const unpublishMut = useMutation({
    mutationFn: () => adminApi.unpublishProduct(id),
    onSuccess: (p) => qc.setQueryData(["admin-product", id], p),
  });

  const createVariantMut = useMutation({
    mutationFn: (data: Parameters<typeof adminApi.createVariant>[1]) =>
      adminApi.createVariant(id, data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-product", id] }),
  });

  // ── Product info edit state ──────────────────────────────────────────────
  const [editing, setEditing] = useState(false);
  const [editForm, setEditForm] = useState({
    title: "", description: "", slug: "",
    visibility: "PUBLIC" as "PUBLIC" | "HIDDEN",
    previewEnabled: true, tags: "", liturgicalPosition: "",
  });

  function startEdit() {
    if (!product) return;
    setEditForm({
      title: product.title,
      description: product.description ?? "",
      slug: product.slug,
      visibility: product.visibility,
      previewEnabled: product.previewEnabled,
      tags: product.tags.join(", "),
      liturgicalPosition: product.liturgicalPosition ?? "",
    });
    setEditing(true);
  }

  function saveEdit() {
    updateMut.mutate(
      {
        title: editForm.title.trim(),
        description: editForm.description.trim() || undefined,
        slug: editForm.slug.trim() || undefined,
        visibility: editForm.visibility,
        previewEnabled: editForm.previewEnabled,
        tags: editForm.tags.split(",").map((t) => t.trim()).filter(Boolean),
        liturgicalPosition: editForm.liturgicalPosition.trim() || "",
      },
      { onSuccess: () => setEditing(false) }
    );
  }

  // ── Add variant form ─────────────────────────────────────────────────────
  const [addVariantOpen, setAddVariantOpen] = useState(false);
  const [variantForm, setVariantForm] = useState({
    sku: "", title: "", priceAmount: "", instrument: "",
    genre: "", difficulty: "", musicalKey: "", sortOrder: "",
  });
  const [variantError, setVariantError] = useState<string | null>(null);

  function submitVariant() {
    setVariantError(null);
    createVariantMut.mutate(
      {
        sku: variantForm.sku.trim(),
        title: variantForm.title.trim(),
        priceAmount: parseInt(variantForm.priceAmount, 10),
        instrument: variantForm.instrument.trim() || undefined,
        genre: variantForm.genre.trim() || undefined,
        difficulty: variantForm.difficulty || undefined,
        musicalKey: variantForm.musicalKey.trim() || undefined,
        sortOrder: variantForm.sortOrder ? parseInt(variantForm.sortOrder, 10) : undefined,
      },
      {
        onSuccess: () => {
          setVariantForm({ sku: "", title: "", priceAmount: "", instrument: "", genre: "", difficulty: "", musicalKey: "", sortOrder: "" });
          setAddVariantOpen(false);
        },
        onError: (err: any) => setVariantError(err.message),
      }
    );
  }

  if (isLoading) return <PageSpinner />;
  if (isError || !product)
    return (
      <div className="p-8 text-center text-gray-500">
        Không tìm thấy sản phẩm.{" "}
        <Link href="/admin/products" className="text-brand-700 underline">Quay lại</Link>
      </div>
    );

  const isPublished = product.status === "PUBLISHED";

  return (
    <div className="p-8 max-w-4xl space-y-6">
      {/* Header */}
      <div>
        <Link href="/admin/products" className="inline-flex items-center gap-1.5 text-sm text-gray-500 hover:text-gray-700 mb-4">
          <ArrowLeft className="h-4 w-4" /> Danh sách sản phẩm
        </Link>
        <div className="flex items-start gap-3 flex-wrap">
          <div className="flex-1 min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <h1 className="text-2xl font-bold text-gray-900 truncate">{product.title}</h1>
              {statusBadge(product.status)}
            </div>
            <p className="text-xs text-gray-400 mt-1 font-mono">{product.slug}</p>
          </div>
          <div className="flex gap-2 shrink-0">
            {isPublished ? (
              <button onClick={() => unpublishMut.mutate()} disabled={unpublishMut.isPending}
                className="btn-outline gap-2 text-red-600 border-red-200 hover:bg-red-50">
                <EyeOff className="h-4 w-4" />
                {unpublishMut.isPending ? "Đang xử lý..." : "Hủy xuất bản"}
              </button>
            ) : (
              <button onClick={() => publishMut.mutate()} disabled={publishMut.isPending}
                className="btn-primary gap-2">
                <Eye className="h-4 w-4" />
                {publishMut.isPending ? "Đang xuất bản..." : "Xuất bản"}
              </button>
            )}
          </div>
        </div>
        {product.updatedAt && (
          <p className="text-xs text-gray-400 mt-1">Cập nhật: {formatDateTime(product.updatedAt)}</p>
        )}
      </div>

      {/* Product info */}
      <div className="card p-6">
        <div className="flex items-center justify-between mb-5">
          <h2 className="font-semibold text-gray-900">Thông tin sản phẩm</h2>
          {!editing ? (
            <button onClick={startEdit} className="btn-outline gap-1.5 py-1.5 text-xs">
              <Pencil className="h-3.5 w-3.5" /> Chỉnh sửa
            </button>
          ) : (
            <div className="flex gap-2">
              <button onClick={saveEdit} disabled={updateMut.isPending} className="btn-primary py-1.5 text-xs gap-1.5">
                <Check className="h-3.5 w-3.5" />{updateMut.isPending ? "Đang lưu..." : "Lưu"}
              </button>
              <button onClick={() => setEditing(false)} className="btn-outline py-1.5 text-xs gap-1.5">
                <X className="h-3.5 w-3.5" /> Hủy
              </button>
            </div>
          )}
        </div>

        {editing ? (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="label">Tiêu đề *</label>
                <input className="input" value={editForm.title}
                  onChange={(e) => setEditForm((f) => ({ ...f, title: e.target.value }))} />
              </div>
              <div>
                <label className="label">Slug</label>
                <input className="input font-mono text-sm" value={editForm.slug}
                  onChange={(e) => setEditForm((f) => ({ ...f, slug: e.target.value }))} />
              </div>
            </div>
            <div>
              <label className="label">Mô tả</label>
              <textarea className="input min-h-[72px] resize-y" value={editForm.description}
                onChange={(e) => setEditForm((f) => ({ ...f, description: e.target.value }))} />
            </div>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="label">Hiển thị</label>
                <select className="input" value={editForm.visibility}
                  onChange={(e) => setEditForm((f) => ({ ...f, visibility: e.target.value as "PUBLIC" | "HIDDEN" }))}>
                  <option value="PUBLIC">Công khai (PUBLIC)</option>
                  <option value="HIDDEN">Ẩn (HIDDEN)</option>
                </select>
              </div>
              <div>
                <label className="label">Tags</label>
                <input className="input" value={editForm.tags}
                  onChange={(e) => setEditForm((f) => ({ ...f, tags: e.target.value }))}
                  placeholder="tag1, tag2, tag3" />
              </div>
            </div>
            <div>
              <label className="label">Vị trí Phụng vụ</label>
              <input className="input" value={editForm.liturgicalPosition}
                onChange={(e) => setEditForm((f) => ({ ...f, liturgicalPosition: e.target.value }))}
                placeholder="Ví dụ: Nhập lễ, Dâng lễ, Hiệp lễ, Kết lễ..." />
            </div>
            <div className="flex items-center gap-3">
              <input type="checkbox" id="previewEdit" checked={editForm.previewEnabled}
                onChange={(e) => setEditForm((f) => ({ ...f, previewEnabled: e.target.checked }))}
                className="h-4 w-4 rounded border-gray-300 text-brand-600" />
              <label htmlFor="previewEdit" className="text-sm text-gray-700">Cho phép preview công khai</label>
            </div>
          </div>
        ) : (
          <dl className="grid grid-cols-1 sm:grid-cols-2 gap-x-8 gap-y-3 text-sm">
            <InfoRow label="Tiêu đề" value={product.title} />
            <InfoRow label="Slug" value={product.slug} mono />
            <InfoRow label="Mô tả" value={product.description ?? "—"} span />
            <InfoRow label="Loại" value={product.productType} />
            <InfoRow label="Hiển thị" value={product.visibility} />
            <InfoRow label="Preview" value={product.previewEnabled ? "Bật" : "Tắt"} />
            <InfoRow label="Vị trí Phụng vụ" value={product.liturgicalPosition ?? "—"} />
            <InfoRow label="Tags" value={product.tags.length ? product.tags.join(", ") : "—"} span />
          </dl>
        )}
      </div>

      {/* Variants */}
      <div className="card overflow-hidden">
        <div className="flex items-center justify-between px-6 py-4 border-b border-gray-100">
          <h2 className="font-semibold text-gray-900">Variants & Files ({product.variants.length})</h2>
          <button onClick={() => setAddVariantOpen((o) => !o)} className="btn-outline gap-1.5 py-1.5 text-xs">
            <Plus className="h-3.5 w-3.5" /> Thêm variant
          </button>
        </div>

        {product.variants.length === 0 && !addVariantOpen && (
          <div className="py-10 text-center text-sm text-gray-400">
            <p className="mb-3">Chưa có variant. Thêm variant để bắt đầu upload PDF và Audio.</p>
            <button onClick={() => setAddVariantOpen(true)} className="btn-primary gap-2 inline-flex">
              <Plus className="h-4 w-4" /> Thêm variant đầu tiên
            </button>
          </div>
        )}

        <div className="divide-y divide-gray-100">
          {product.variants.map((variant) => (
            <VariantCard
              key={variant.id}
              variant={variant}
              productId={id}
              onUpdated={() => qc.invalidateQueries({ queryKey: ["admin-product", id] })}
            />
          ))}
        </div>

        {/* Add variant form */}
        {addVariantOpen && (
          <div className="border-t border-gray-200 bg-gray-50 p-6">
            <h3 className="text-sm font-semibold text-gray-700 mb-4">Thêm variant mới</h3>
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 mb-3">
              <div>
                <label className="label text-xs">SKU *</label>
                <input className="input text-sm" value={variantForm.sku}
                  onChange={(e) => setVariantForm((f) => ({ ...f, sku: e.target.value }))}
                  placeholder="PIANO-001" />
              </div>
              <div className="sm:col-span-2">
                <label className="label text-xs">Tiêu đề *</label>
                <input className="input text-sm" value={variantForm.title}
                  onChange={(e) => setVariantForm((f) => ({ ...f, title: e.target.value }))}
                  placeholder="Piano Solo — Bản đầy đủ" />
              </div>
            </div>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-3">
              <div>
                <label className="label text-xs">Giá (VND) *</label>
                <input className="input text-sm" type="number" min="0" value={variantForm.priceAmount}
                  onChange={(e) => setVariantForm((f) => ({ ...f, priceAmount: e.target.value }))}
                  placeholder="150000" />
              </div>
              <div>
                <label className="label text-xs">Nhạc cụ</label>
                <input className="input text-sm" value={variantForm.instrument}
                  onChange={(e) => setVariantForm((f) => ({ ...f, instrument: e.target.value }))}
                  placeholder="Piano" />
              </div>
              <div>
                <label className="label text-xs">Thể loại</label>
                <input className="input text-sm" value={variantForm.genre}
                  onChange={(e) => setVariantForm((f) => ({ ...f, genre: e.target.value }))}
                  placeholder="Classical" />
              </div>
              <div>
                <label className="label text-xs">Độ khó</label>
                <select className="input text-sm" value={variantForm.difficulty}
                  onChange={(e) => setVariantForm((f) => ({ ...f, difficulty: e.target.value }))}>
                  {DIFFICULTIES.map((d) => <option key={d.value} value={d.value}>{d.label}</option>)}
                </select>
              </div>
            </div>
            <div className="grid grid-cols-2 gap-3 mb-4">
              <div>
                <label className="label text-xs">Giọng nhạc</label>
                <input className="input text-sm" value={variantForm.musicalKey}
                  onChange={(e) => setVariantForm((f) => ({ ...f, musicalKey: e.target.value }))}
                  placeholder="C Major" />
              </div>
              <div>
                <label className="label text-xs">Thứ tự hiển thị</label>
                <input className="input text-sm" type="number" value={variantForm.sortOrder}
                  onChange={(e) => setVariantForm((f) => ({ ...f, sortOrder: e.target.value }))}
                  placeholder="0" />
              </div>
            </div>
            {variantError && <p className="text-sm text-red-600 mb-3">{variantError}</p>}
            <div className="flex gap-2">
              <button onClick={submitVariant}
                disabled={!variantForm.sku || !variantForm.title || !variantForm.priceAmount || createVariantMut.isPending}
                className="btn-primary text-sm">
                {createVariantMut.isPending ? "Đang tạo..." : "Tạo variant"}
              </button>
              <button onClick={() => setAddVariantOpen(false)} className="btn-outline text-sm">Hủy</button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

// ── VariantCard ───────────────────────────────────────────────────────────────

function VariantCard({ variant, productId, onUpdated }: { variant: Variant; productId: string; onUpdated: () => void }) {
  const [editOpen, setEditOpen] = useState(false);
  const [editForm, setEditForm] = useState({
    title: variant.title,
    priceAmount: String(variant.priceAmount),
    instrument: variant.instrument ?? "",
    genre: variant.genre ?? "",
    difficulty: variant.difficulty ?? "",
    musicalKey: variant.musicalKey ?? "",
    sortOrder: String(variant.sortOrder),
  });
  const [editError, setEditError] = useState<string | null>(null);

  const deleteVariantMut = useMutation({
    mutationFn: () => adminApi.deleteVariant(productId, variant.id),
    onSuccess: onUpdated,
  });

  const updateMut = useMutation({
    mutationFn: (data: Parameters<typeof adminApi.updateVariant>[1]) =>
      adminApi.updateVariant(variant.id, data),
    onSuccess: () => { setEditOpen(false); onUpdated(); },
    onError: (err: any) => setEditError(err.message),
  });

  function saveVariant() {
    setEditError(null);
    updateMut.mutate({
      title: editForm.title.trim(),
      priceAmount: parseInt(editForm.priceAmount, 10),
      instrument: editForm.instrument.trim() || undefined,
      genre: editForm.genre.trim() || undefined,
      difficulty: editForm.difficulty || undefined,
      musicalKey: editForm.musicalKey.trim() || undefined,
      sortOrder: editForm.sortOrder ? parseInt(editForm.sortOrder, 10) : undefined,
    });
  }

  const assets = variant.mediaAssets ?? [];
  const hasPdf = assets.some((a) => a.mediaType === "PDF_ORIGINAL");
  const hasAudioFull = assets.some((a) => a.mediaType === "AUDIO_FULL");

  return (
    <div>
      {/* Variant header */}
      <div className="flex items-center gap-3 px-6 py-4">
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-2 flex-wrap">
            <span className="font-medium text-gray-900">{variant.title}</span>

            <span className="text-xs text-gray-400 font-mono bg-gray-100 px-1.5 py-0.5 rounded">{variant.sku}</span>
            {!hasPdf && <span className="text-[10px] bg-amber-100 text-amber-700 px-1.5 py-0.5 rounded font-medium">Thiếu PDF</span>}
            {!hasAudioFull && <span className="text-[10px] bg-amber-100 text-amber-700 px-1.5 py-0.5 rounded font-medium">Thiếu Audio</span>}
          </div>
          <div className="flex items-center gap-3 mt-0.5 flex-wrap text-xs text-gray-500">
            <span className="font-medium text-brand-700">{formatPrice(variant.priceAmount, variant.currency)}</span>
            {variant.instrument && <span>{variant.instrument}</span>}
            {variant.genre && <span>{variant.genre}</span>}
            {variant.difficulty && <span>{difficultyLabel(variant.difficulty)}</span>}
          </div>
        </div>
        <div className="flex gap-1 shrink-0">
          <button
            onClick={() => setEditOpen((o) => !o)}
            className="btn-ghost p-1.5 text-gray-400 hover:text-brand-700"
            title="Sửa thông tin variant"
          >
            <Pencil className="h-3.5 w-3.5" />
          </button>
          <button
            onClick={() => { if (confirm(`Xóa variant "${variant.title}"?`)) deleteVariantMut.mutate(); }}
            disabled={deleteVariantMut.isPending}
            className="btn-ghost p-1.5 text-gray-400 hover:text-red-600"
            title="Xóa variant"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        </div>
      </div>

      {/* Edit form (collapsible) */}
      {editOpen && (
        <div className="mx-6 mb-4 card p-4 space-y-3">
          <h4 className="text-xs font-semibold text-gray-600 uppercase tracking-wide">Chỉnh sửa thông tin variant</h4>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label text-xs">Tiêu đề</label>
              <input className="input text-sm" value={editForm.title}
                onChange={(e) => setEditForm((f) => ({ ...f, title: e.target.value }))} />
            </div>
            <div>
              <label className="label text-xs">Giá (VND)</label>
              <input className="input text-sm" type="number" min="0" value={editForm.priceAmount}
                onChange={(e) => setEditForm((f) => ({ ...f, priceAmount: e.target.value }))} />
            </div>
            <div>
              <label className="label text-xs">Nhạc cụ</label>
              <input className="input text-sm" value={editForm.instrument}
                onChange={(e) => setEditForm((f) => ({ ...f, instrument: e.target.value }))} />
            </div>
            <div>
              <label className="label text-xs">Thể loại</label>
              <input className="input text-sm" value={editForm.genre}
                onChange={(e) => setEditForm((f) => ({ ...f, genre: e.target.value }))} />
            </div>
            <div>
              <label className="label text-xs">Độ khó</label>
              <select className="input text-sm" value={editForm.difficulty}
                onChange={(e) => setEditForm((f) => ({ ...f, difficulty: e.target.value }))}>
                {DIFFICULTIES.map((d) => <option key={d.value} value={d.value}>{d.label}</option>)}
              </select>
            </div>
            <div>
              <label className="label text-xs">Giọng nhạc</label>
              <input className="input text-sm" value={editForm.musicalKey}
                onChange={(e) => setEditForm((f) => ({ ...f, musicalKey: e.target.value }))} />
            </div>
          </div>
          {editError && <p className="text-sm text-red-600">{editError}</p>}
          <div className="flex gap-2">
            <button onClick={saveVariant} disabled={updateMut.isPending} className="btn-primary text-xs py-1.5">
              {updateMut.isPending ? "Đang lưu..." : "Lưu"}
            </button>
            <button onClick={() => setEditOpen(false)} className="btn-outline text-xs py-1.5">Hủy</button>
          </div>
        </div>
      )}

      {/* Media & Upload — ALWAYS VISIBLE */}
      <div className="mx-6 mb-5 rounded-xl border border-gray-200 overflow-hidden">
        {/* Current files */}
        <div className="px-4 py-3 bg-gray-50 border-b border-gray-100">
          <p className="text-xs font-semibold text-gray-500 uppercase tracking-wide mb-2">Files đã upload</p>
          {assets.length === 0 ? (
            <p className="text-sm text-gray-400 italic">Chưa có file nào — upload PDF và Audio bên dưới ↓</p>
          ) : (
            <div className="space-y-1.5">
              {assets.map((asset) => (
                <MediaAssetRow key={asset.id} asset={asset} onDone={onUpdated} />
              ))}
            </div>
          )}
        </div>

        {/* Upload buttons */}
        <div className="px-4 py-4">
          <p className="text-xs font-semibold text-gray-500 uppercase tracking-wide mb-3">Upload file mới</p>
          <div className="flex flex-wrap gap-2">
            <UploadBtn variantId={variant.id} mediaType="PDF_ORIGINAL" label="PDF bản gốc"
              icon={<FileText className="h-3.5 w-3.5" />} accept=".pdf"
              hint="Preview tự động sinh sau upload" onDone={onUpdated} />
            <UploadBtn variantId={variant.id} mediaType="AUDIO_FULL" label="MP3 đầy đủ"
              icon={<Music className="h-3.5 w-3.5" />} accept=".mp3,.wav,.ogg,.flac" onDone={onUpdated} />
            <UploadBtn variantId={variant.id} mediaType="AUDIO_PREVIEW" label="MP3 preview"
              icon={<Music className="h-3.5 w-3.5" />} accept=".mp3,.wav,.ogg" onDone={onUpdated} />
            <UploadBtn variantId={variant.id} mediaType="THUMBNAIL" label="Ảnh bìa"
              icon={<Image className="h-3.5 w-3.5" />} accept=".jpg,.jpeg,.png,.webp" onDone={onUpdated} />
          </div>
        </div>
      </div>
    </div>
  );
}

// ── UploadBtn — self-contained upload button ──────────────────────────────────

function UploadBtn({
  variantId, mediaType, label, icon, accept, hint, onDone,
}: {
  variantId: string;
  mediaType: string;
  label: string;
  icon: React.ReactNode;
  accept: string;
  hint?: string;
  onDone: () => void;
}) {
  const fileRef = useRef<HTMLInputElement>(null);
  const [error, setError] = useState<string | null>(null);

  const uploadMut = useMutation({
    mutationFn: (file: File) => adminApi.uploadMedia(variantId, mediaType, file),
    onSuccess: () => { onDone(); setError(null); },
    onError: (err: any) => setError(err.message),
    onSettled: () => { if (fileRef.current) fileRef.current.value = ""; },
  });

  return (
    <div className="flex flex-col gap-1">
      <label
        title={hint}
        className={cn(
          "inline-flex items-center gap-1.5 cursor-pointer rounded-lg border px-3 py-2 text-xs font-medium transition-colors",
          uploadMut.isPending
            ? "border-brand-200 bg-brand-50 text-brand-600 cursor-not-allowed opacity-75"
            : "border-gray-300 bg-white text-gray-700 hover:border-brand-400 hover:bg-brand-50 hover:text-brand-700"
        )}
      >
        {uploadMut.isPending ? <Spinner className="h-3.5 w-3.5" /> : icon}
        {uploadMut.isPending ? "Đang upload..." : label}
        {uploadMut.isSuccess && <Check className="h-3 w-3 text-green-600" />}
        <input ref={fileRef} type="file" className="hidden" accept={accept}
          disabled={uploadMut.isPending}
          onChange={(e) => {
            const file = e.target.files?.[0];
            if (file) { setError(null); uploadMut.mutate(file); }
          }} />
      </label>
      {hint && !uploadMut.isPending && !uploadMut.isSuccess && (
        <p className="text-[10px] text-amber-600 max-w-[160px] leading-tight">{hint}</p>
      )}
      {uploadMut.isSuccess && (
        <p className="text-[10px] text-green-600">✓ {mediaType === "PDF_ORIGINAL" ? "Đang tạo preview..." : "Thành công"}</p>
      )}
      {error && <p className="text-[10px] text-red-600 max-w-[160px]">{error}</p>}
    </div>
  );
}

// ── MediaAssetRow ─────────────────────────────────────────────────────────────

function MediaAssetRow({ asset, onDone }: { asset: MediaAsset; onDone: () => void }) {
  const label = MEDIA_TYPE_LABELS[asset.mediaType] ?? asset.mediaType;
  const isPending = asset.processingStatus === "PENDING";
  const isFailed = asset.processingStatus === "FAILED";

  const deleteMut = useMutation({
    mutationFn: () => adminApi.deleteMedia(asset.id),
    onSuccess: onDone,
  });

  return (
    <div className="flex items-center gap-3 rounded-lg bg-white border border-gray-100 px-3 py-2 text-sm">
      <span className="text-gray-700 flex-1 truncate">{label}</span>
      {isPending && (
        <span className="flex items-center gap-1 text-[10px] text-amber-600 badge badge-yellow">
          <RefreshCw className="h-3 w-3 animate-spin" /> Đang xử lý
        </span>
      )}
      {isFailed && <span className="badge badge-red text-[10px]">Lỗi</span>}
      {!isPending && !isFailed && <span className="badge badge-green text-[10px]">Sẵn sàng</span>}
      {asset.publicUrl && !isPending && !isFailed && (
        <a href={asset.publicUrl} target="_blank" rel="noopener noreferrer"
          className="text-xs text-brand-700 hover:underline shrink-0">
          Xem
        </a>
      )}
      <button
        onClick={() => {
          if (!isPending && !confirm(`Xóa file "${label}"?`)) return;
          deleteMut.mutate();
        }}
        disabled={deleteMut.isPending}
        title={isPending ? "Hủy xử lý" : "Xóa file"}
        className="p-0.5 rounded text-gray-400 hover:text-red-500 hover:bg-red-50 transition-colors disabled:opacity-50 shrink-0"
      >
        <X className="h-3.5 w-3.5" />
      </button>
    </div>
  );
}

// ── InfoRow ───────────────────────────────────────────────────────────────────

function InfoRow({ label, value, mono, span }: { label: string; value: string; mono?: boolean; span?: boolean }) {
  return (
    <div className={span ? "sm:col-span-2" : ""}>
      <dt className="text-xs text-gray-400 mb-0.5">{label}</dt>
      <dd className={cn("text-gray-900", mono && "font-mono text-sm")}>{value}</dd>
    </div>
  );
}
