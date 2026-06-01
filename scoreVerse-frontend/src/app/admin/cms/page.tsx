"use client";

import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Plus, Check, X, Pencil, Eye, EyeOff, Trash2 } from "lucide-react";
import { adminApi } from "@/lib/api-client";
import { formatDateTime } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";
import type { CmsPage } from "@/lib/types";
import { cn } from "@/lib/utils";

const PAGE_TYPES = [
  { value: "ABOUT", label: "About (Giới thiệu)" },
  { value: "BLOG", label: "Blog / Tin tức" },
  { value: "LANDING", label: "Landing (Trang đích)" },
] as const;

type PageType = (typeof PAGE_TYPES)[number]["value"];

export default function AdminCmsPage() {
  const qc = useQueryClient();
  const [createOpen, setCreateOpen] = useState(false);

  const { data: pages, isLoading } = useQuery({
    queryKey: ["admin-cms-pages"],
    queryFn: adminApi.listCmsPages,
  });

  const createMut = useMutation({
    mutationFn: adminApi.createCmsPage,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["admin-cms-pages"] });
      setCreateOpen(false);
    },
  });

  const updateMut = useMutation({
    mutationFn: ({ id, data }: { id: string; data: Parameters<typeof adminApi.updateCmsPage>[1] }) =>
      adminApi.updateCmsPage(id, data),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-cms-pages"] }),
  });

  const deleteMut = useMutation({
    mutationFn: (id: string) => adminApi.deleteCmsPage(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-cms-pages"] }),
  });

  if (isLoading) return <PageSpinner />;

  return (
    <div className="p-8 max-w-4xl">
      <div className="flex items-start justify-between mb-6">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">CMS Pages</h1>
          <p className="text-sm text-gray-500 mt-1">Quản lý nội dung trang tĩnh</p>
        </div>
        <button
          onClick={() => setCreateOpen((o) => !o)}
          className="btn-primary gap-2"
        >
          <Plus className="h-4 w-4" /> Tạo trang mới
        </button>
      </div>

      {/* Create form */}
      {createOpen && (
        <CreateCmsForm
          onSubmit={(data) => createMut.mutate(data)}
          isPending={createMut.isPending}
          error={createMut.error ? (createMut.error as any).message : null}
          onCancel={() => setCreateOpen(false)}
        />
      )}

      {/* Pages list */}
      <div className="space-y-4">
        {pages?.map((page) => (
          <CmsPageCard
            key={page.id}
            page={page}
            onUpdate={(data) => updateMut.mutate({ id: page.id, data })}
            onDelete={() => { if (confirm(`Xóa trang "${page.title}"?`)) deleteMut.mutate(page.id); }}
            isPending={updateMut.isPending}
          />
        ))}
        {(pages?.length ?? 0) === 0 && !createOpen && (
          <div className="card py-16 text-center text-gray-400">
            <p className="mb-3">Chưa có trang CMS nào.</p>
            <button onClick={() => setCreateOpen(true)} className="btn-primary gap-2 inline-flex">
              <Plus className="h-4 w-4" /> Tạo trang đầu tiên
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

// ── CreateCmsForm ─────────────────────────────────────────────────────────────

function CreateCmsForm({
  onSubmit,
  isPending,
  error,
  onCancel,
}: {
  onSubmit: (data: Parameters<typeof adminApi.createCmsPage>[0]) => void;
  isPending: boolean;
  error: string | null;
  onCancel: () => void;
}) {
  const [form, setForm] = useState({
    slug: "",
    pageType: "ABOUT" as PageType,
    title: "",
    body: "",
  });

  return (
    <div className="card p-6 mb-6 border-brand-200 bg-brand-50/30">
      <h3 className="font-semibold text-gray-900 mb-4">Tạo trang CMS mới</h3>
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 mb-4">
        <div>
          <label className="label">Tiêu đề *</label>
          <input
            className="input"
            value={form.title}
            onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
            placeholder="Giới thiệu về tôi"
          />
        </div>
        <div>
          <label className="label">Slug *</label>
          <input
            className="input font-mono text-sm"
            value={form.slug}
            onChange={(e) => setForm((f) => ({ ...f, slug: e.target.value }))}
            placeholder="about"
          />
        </div>
        <div>
          <label className="label">Loại trang *</label>
          <select
            className="input"
            value={form.pageType}
            onChange={(e) => setForm((f) => ({ ...f, pageType: e.target.value as PageType }))}
          >
            {PAGE_TYPES.map((t) => (
              <option key={t.value} value={t.value}>{t.label}</option>
            ))}
          </select>
        </div>
      </div>
      <div className="mb-4">
        <label className="label">Nội dung (Body)</label>
        <textarea
          className="input min-h-[140px] resize-y font-mono text-sm"
          value={form.body}
          onChange={(e) => setForm((f) => ({ ...f, body: e.target.value }))}
          placeholder="Hỗ trợ Markdown hoặc HTML..."
        />
      </div>
      {error && <p className="text-sm text-red-600 mb-3">{error}</p>}
      <div className="flex gap-2">
        <button
          onClick={() => onSubmit({ ...form, body: form.body || undefined })}
          disabled={!form.title || !form.slug || isPending}
          className="btn-primary"
        >
          {isPending ? "Đang tạo..." : "Tạo trang"}
        </button>
        <button onClick={onCancel} className="btn-outline">
          Hủy
        </button>
      </div>
    </div>
  );
}

// ── CmsPageCard ───────────────────────────────────────────────────────────────

function CmsPageCard({
  page,
  onUpdate,
  onDelete,
  isPending,
}: {
  page: CmsPage;
  onUpdate: (data: Parameters<typeof adminApi.updateCmsPage>[1]) => void;
  onDelete: () => void;
  isPending: boolean;
}) {
  const [editing, setEditing] = useState(false);
  const [form, setForm] = useState({
    title: page.title,
    slug: page.slug,
    pageType: page.pageType as PageType,
    body: page.body ?? "",
  });
  const [saveError, setSaveError] = useState<string | null>(null);

  function startEdit() {
    setForm({ title: page.title, slug: page.slug, pageType: page.pageType as PageType, body: page.body ?? "" });
    setEditing(true);
    setSaveError(null);
  }

  function save() {
    onUpdate(
      {
        title: form.title.trim(),
        slug: form.slug.trim(),
        pageType: form.pageType,
        body: form.body.trim() || undefined,
      }
    );
    setEditing(false);
  }

  function togglePublish() {
    onUpdate({ published: !page.published });
  }

  return (
    <div className="card p-5">
      <div className="flex items-start gap-3 flex-wrap">
        <div className="flex-1 min-w-0">
          <div className="flex items-center gap-2 flex-wrap mb-1">
            <span className="font-semibold text-gray-900">{page.title}</span>
            <span className="badge badge-gray text-[10px]">{page.pageType}</span>
            {page.published ? (
              <span className="badge badge-green text-[10px]">Đã xuất bản</span>
            ) : (
              <span className="badge badge-yellow text-[10px]">Nháp</span>
            )}
          </div>
          <p className="text-xs text-gray-400 font-mono">
            /cms/pages/{page.slug}
          </p>
          <p className="text-xs text-gray-400 mt-0.5">
            Cập nhật: {formatDateTime(page.updatedAt)}
          </p>
        </div>
        <div className="flex items-center gap-1 shrink-0">
          <button
            onClick={togglePublish}
            disabled={isPending}
            className={cn(
              "btn-outline gap-1.5 py-1.5 text-xs",
              page.published
                ? "text-red-600 border-red-200 hover:bg-red-50"
                : "text-green-700 border-green-200 hover:bg-green-50"
            )}
          >
            {page.published ? (
              <><EyeOff className="h-3.5 w-3.5" /> Hủy xuất bản</>
            ) : (
              <><Eye className="h-3.5 w-3.5" /> Xuất bản</>
            )}
          </button>
          <button
            onClick={editing ? () => setEditing(false) : startEdit}
            className="btn-ghost p-1.5 text-gray-400 hover:text-brand-700"
          >
            {editing ? <X className="h-4 w-4" /> : <Pencil className="h-4 w-4" />}
          </button>
          <button
            onClick={onDelete}
            className="btn-ghost p-1.5 text-gray-400 hover:text-red-600"
            title="Xóa trang"
          >
            <Trash2 className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Inline edit */}
      {editing && (
        <div className="mt-4 pt-4 border-t border-gray-100 space-y-3">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="label text-xs">Tiêu đề</label>
              <input
                className="input text-sm"
                value={form.title}
                onChange={(e) => setForm((f) => ({ ...f, title: e.target.value }))}
              />
            </div>
            <div>
              <label className="label text-xs">Slug</label>
              <input
                className="input text-sm font-mono"
                value={form.slug}
                onChange={(e) => setForm((f) => ({ ...f, slug: e.target.value }))}
              />
            </div>
            <div>
              <label className="label text-xs">Loại trang</label>
              <select
                className="input text-sm"
                value={form.pageType}
                onChange={(e) => setForm((f) => ({ ...f, pageType: e.target.value as PageType }))}
              >
                {PAGE_TYPES.map((t) => (
                  <option key={t.value} value={t.value}>{t.label}</option>
                ))}
              </select>
            </div>
          </div>
          <div>
            <label className="label text-xs">Nội dung (Body)</label>
            <textarea
              className="input min-h-[160px] resize-y font-mono text-sm"
              value={form.body}
              onChange={(e) => setForm((f) => ({ ...f, body: e.target.value }))}
            />
          </div>
          {saveError && <p className="text-sm text-red-600">{saveError}</p>}
          <div className="flex gap-2">
            <button
              onClick={save}
              disabled={!form.title || !form.slug || isPending}
              className="btn-primary text-sm gap-1.5"
            >
              <Check className="h-3.5 w-3.5" />
              {isPending ? "Đang lưu..." : "Lưu"}
            </button>
            <button onClick={() => setEditing(false)} className="btn-outline text-sm">
              Hủy
            </button>
          </div>
        </div>
      )}

      {/* Body preview */}
      {!editing && page.body && (
        <div className="mt-3 pt-3 border-t border-gray-100">
          <p className="text-xs text-gray-400 mb-1">Nội dung (preview):</p>
          <p className="text-sm text-gray-600 line-clamp-3 whitespace-pre-wrap">
            {page.body}
          </p>
        </div>
      )}
    </div>
  );
}
