"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import Link from "next/link";
import { useMutation } from "@tanstack/react-query";
import { ArrowLeft } from "lucide-react";
import { adminApi } from "@/lib/api-client";
import type { ProductType } from "@/lib/types";

const PRODUCT_TYPES: { value: ProductType; label: string }[] = [
  { value: "SHEET_MUSIC", label: "Sheet Music (PDF + Audio)" },
  { value: "AUDIO", label: "Audio" },
  { value: "BUNDLE", label: "Bundle" },
];

function slugify(title: string) {
  return title
    .toLowerCase()
    .normalize("NFD")
    .replace(/[̀-ͯ]/g, "")
    .replace(/[đĐ]/g, "d")
    .replace(/[^a-z0-9\s-]/g, "")
    .trim()
    .replace(/\s+/g, "-");
}

export default function NewProductPage() {
  const router = useRouter();
  const [form, setForm] = useState({
    title: "",
    slug: "",
    description: "",
    productType: "SHEET_MUSIC" as ProductType,
    previewEnabled: true,
    tags: "",
    liturgicalPosition: "",
  });
  const [slugTouched, setSlugTouched] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const setField = <K extends keyof typeof form>(k: K, v: (typeof form)[K]) =>
    setForm((f) => ({ ...f, [k]: v }));

  const createMut = useMutation({
    mutationFn: () =>
      adminApi.createProduct({
        title: form.title.trim(),
        description: form.description.trim() || undefined,
        productType: form.productType,
        slug: form.slug.trim() || undefined,
        previewEnabled: form.previewEnabled,
        tags: form.tags
          .split(",")
          .map((t) => t.trim())
          .filter(Boolean),
        liturgicalPosition: form.liturgicalPosition.trim() || undefined,
      }),
    onSuccess: (product) => router.push(`/admin/products/${product.id}`),
    onError: (err: any) => setError(err.message ?? "Lỗi không xác định"),
  });

  return (
    <div className="p-8 max-w-2xl">
      <Link
        href="/admin/products"
        className="inline-flex items-center gap-1.5 text-sm text-gray-500 hover:text-gray-700 mb-6"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>

      <h1 className="text-2xl font-bold text-gray-900 mb-8">Thêm sản phẩm mới</h1>

      <div className="card p-6 space-y-5">
        <div>
          <label className="label">Tiêu đề *</label>
          <input
            className="input"
            value={form.title}
            onChange={(e) => {
              const title = e.target.value;
              setField("title", title);
              if (!slugTouched) setField("slug", slugify(title));
            }}
            placeholder="Ví dụ: Nocturne Op. 9 No. 2"
          />
        </div>

        <div>
          <label className="label">Slug (URL)</label>
          <div className="flex items-center gap-2">
            <span className="text-sm text-gray-400 shrink-0">/products/</span>
            <input
              className="input font-mono text-sm"
              value={form.slug}
              onChange={(e) => {
                setSlugTouched(true);
                setField("slug", e.target.value);
              }}
              placeholder="tu-dong-tu-tieu-de"
            />
          </div>
          <p className="text-xs text-gray-400 mt-1">Để trống để tự động sinh từ tiêu đề</p>
        </div>

        <div>
          <label className="label">Mô tả</label>
          <textarea
            className="input min-h-[80px] resize-y"
            value={form.description}
            onChange={(e) => setField("description", e.target.value)}
            placeholder="Mô tả ngắn về bản nhạc..."
          />
        </div>

        <div>
          <label className="label">Loại sản phẩm *</label>
          <select
            className="input"
            value={form.productType}
            onChange={(e) => setField("productType", e.target.value as ProductType)}
          >
            {PRODUCT_TYPES.map((t) => (
              <option key={t.value} value={t.value}>
                {t.label}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label className="label">Tags</label>
          <input
            className="input"
            value={form.tags}
            onChange={(e) => setField("tags", e.target.value)}
            placeholder="chopin, nocturne, piano (cách nhau bằng dấu phẩy)"
          />
        </div>

        <div>
          <label className="label">Vị trí Phụng vụ</label>
          <input
            className="input"
            value={form.liturgicalPosition}
            onChange={(e) => setField("liturgicalPosition", e.target.value)}
            placeholder="Ví dụ: Nhập lễ, Dâng lễ, Hiệp lễ, Kết lễ..."
          />
        </div>

        <div className="flex items-center gap-3">
          <input
            type="checkbox"
            id="previewEnabled"
            checked={form.previewEnabled}
            onChange={(e) => setField("previewEnabled", e.target.checked)}
            className="h-4 w-4 rounded border-gray-300 text-brand-600 focus:ring-brand-500"
          />
          <label htmlFor="previewEnabled" className="text-sm text-gray-700">
            Cho phép preview công khai
          </label>
        </div>

        {error && (
          <p className="text-sm text-red-600 bg-red-50 rounded-lg px-3 py-2">{error}</p>
        )}

        <div className="flex gap-3 pt-2 border-t border-gray-100">
          <button
            onClick={() => createMut.mutate()}
            disabled={!form.title.trim() || createMut.isPending}
            className="btn-primary"
          >
            {createMut.isPending ? "Đang tạo..." : "Tạo sản phẩm"}
          </button>
          <button onClick={() => router.back()} className="btn-outline">
            Hủy
          </button>
        </div>
      </div>
    </div>
  );
}
