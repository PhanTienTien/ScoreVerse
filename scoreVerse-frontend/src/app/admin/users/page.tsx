"use client";

import { useState, useCallback } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import {
  ShieldCheck, ShieldOff, Pencil, Trash2, Plus,
  Search, X, Crown, ChevronLeft, ChevronRight, Eye, EyeOff,
} from "lucide-react";
import { adminApi } from "@/lib/api-client";
import { formatDateTime, formatDate } from "@/lib/utils";
import { PageSpinner, Spinner } from "@/components/ui/spinner";
import { cn } from "@/lib/utils";
import type { AdminUserSummary } from "@/lib/types";

const SUB_STATUS_LABEL: Record<string, string> = {
  ACTIVE:          "Đang hoạt động",
  CANCELLED:       "Đã hủy (còn hiệu lực)",
  EXPIRED:         "Đã hết hạn",
  PENDING_PAYMENT: "Chờ thanh toán",
};

// ── Main Page ─────────────────────────────────────────────────────────────────

export default function AdminUsersPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [appliedSearch, setAppliedSearch] = useState("");

  // Modal state
  const [createOpen, setCreateOpen] = useState(false);
  const [editUser, setEditUser] = useState<AdminUserSummary | null>(null);

  const applySearch = useCallback(() => { setPage(0); setAppliedSearch(search); }, [search]);
  const clearSearch = () => { setSearch(""); setAppliedSearch(""); setPage(0); };

  const { data, isLoading } = useQuery({
    queryKey: ["admin-users", page, appliedSearch],
    queryFn: () => adminApi.listUsers(page, 20, appliedSearch || undefined),
  });

  const deleteMut = useMutation({
    mutationFn: (id: string) => adminApi.deleteUser(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-users"] }),
  });

  const statusMut = useMutation({
    mutationFn: ({ id, status }: { id: string; status: "ACTIVE" | "DISABLED" }) =>
      adminApi.updateUserStatus(id, status),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-users"] }),
  });

  if (isLoading) return <PageSpinner />;
  const totalPages = data?.totalPages ?? 0;

  return (
    <div className="p-8">
      {/* Header */}
      <div className="flex items-start justify-between mb-5">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Người dùng</h1>
          <p className="text-sm text-gray-500 mt-1">
            {data?.totalElements ?? 0} tài khoản{appliedSearch && ` — "${appliedSearch}"`}
          </p>
        </div>
        <div className="flex items-center gap-3">
          <div className="flex gap-3">
            <div className="text-center px-3 py-1.5 rounded-xl bg-green-50 border border-green-100">
              <p className="text-base font-bold text-green-700">{data?.items.filter(u => u.hasPro).length ?? 0}</p>
              <p className="text-[11px] text-green-600">Đang dùng Pro</p>
            </div>
            <div className="text-center px-3 py-1.5 rounded-xl bg-red-50 border border-red-100">
              <p className="text-base font-bold text-red-700">{data?.items.filter(u => u.status === "DISABLED").length ?? 0}</p>
              <p className="text-[11px] text-red-600">Đã khóa</p>
            </div>
          </div>
          <button onClick={() => setCreateOpen(true)} className="btn-primary gap-2">
            <Plus className="h-4 w-4" /> Thêm người dùng
          </button>
        </div>
      </div>

      {/* Search */}
      <div className="flex gap-2 mb-5">
        <div className="relative flex-1 max-w-sm">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4 text-gray-400 pointer-events-none" />
          <input
            className="input pl-9 text-sm w-full"
            placeholder="Tìm theo email..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && applySearch()}
          />
        </div>
        <button onClick={applySearch} className="btn-primary text-sm px-4">Tìm</button>
        {appliedSearch && (
          <button onClick={clearSearch} className="btn-outline text-sm gap-1.5">
            <X className="h-3.5 w-3.5" /> Xóa
          </button>
        )}
      </div>

      {/* Table */}
      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="border-b border-gray-200 bg-gray-50">
              <tr>
                <th className="px-4 py-3 text-left font-medium text-gray-500">Email</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500">Vai trò</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500">Tài khoản</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500">Gói Pro</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500">Hết hạn</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500">Ngày đăng ký</th>
                <th className="px-4 py-3 text-right font-medium text-gray-500">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {data?.items.map((user) => (
                <tr key={user.id} className="hover:bg-gray-50 transition-colors">
                  <td className="px-4 py-3 font-medium text-gray-900">{user.email}</td>
                  <td className="px-4 py-3">
                    <span className={cn("badge text-[10px]", user.role === "ADMIN" ? "badge-purple" : "badge-gray")}>
                      {user.role === "ADMIN" ? "Admin" : "Khách hàng"}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    <span className={cn("badge text-[10px]", user.status === "ACTIVE" ? "badge-green" : "badge-red")}>
                      {user.status === "ACTIVE" ? "Hoạt động" : "Đã khóa"}
                    </span>
                  </td>
                  <td className="px-4 py-3">
                    {user.hasPro ? (
                      <div className="flex items-center gap-1.5">
                        <Crown className="h-3.5 w-3.5 text-yellow-500 shrink-0" />
                        <div>
                          <p className="text-xs font-medium text-gray-900">{user.planName}</p>
                          <p className="text-[10px] text-green-600">{SUB_STATUS_LABEL[user.subscriptionStatus ?? ""] ?? user.subscriptionStatus}</p>
                        </div>
                      </div>
                    ) : user.planName ? (
                      <div>
                        <p className="text-xs text-gray-500">{user.planName}</p>
                        <p className="text-[10px] text-gray-400">{SUB_STATUS_LABEL[user.subscriptionStatus ?? ""] ?? user.subscriptionStatus}</p>
                      </div>
                    ) : (
                      <span className="text-xs text-gray-400">Chưa đăng ký</span>
                    )}
                  </td>
                  <td className="px-4 py-3 text-xs text-gray-500">
                    {user.subscriptionEnd ? formatDate(user.subscriptionEnd) : "—"}
                  </td>
                  <td className="px-4 py-3 text-xs text-gray-400 whitespace-nowrap">
                    {formatDateTime(user.createdAt)}
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-1">
                      <button
                        onClick={() => {
                          const next = user.status === "ACTIVE" ? "DISABLED" : "ACTIVE";
                          if (confirm(`${next === "DISABLED" ? "Khóa" : "Mở khóa"} tài khoản ${user.email}?`))
                            statusMut.mutate({ id: user.id, status: next });
                        }}
                        disabled={statusMut.isPending}
                        title={user.status === "ACTIVE" ? "Khóa tài khoản" : "Mở khóa tài khoản"}
                        className={cn("btn-ghost p-1.5", user.status === "ACTIVE" ? "text-gray-500 hover:text-red-600" : "text-gray-400 hover:text-green-600")}
                      >
                        {user.status === "ACTIVE" ? <ShieldOff className="h-4 w-4" /> : <ShieldCheck className="h-4 w-4" />}
                      </button>
                      <button
                        onClick={() => setEditUser(user)}
                        title="Chỉnh sửa"
                        className="btn-ghost p-1.5 text-gray-500 hover:text-brand-700"
                      >
                        <Pencil className="h-4 w-4" />
                      </button>
                      <button
                        onClick={() => {
                          if (confirm(`Xóa tài khoản ${user.email}? Hành động này không thể hoàn tác.`))
                            deleteMut.mutate(user.id);
                        }}
                        disabled={deleteMut.isPending}
                        title="Xóa tài khoản"
                        className="btn-ghost p-1.5 text-gray-500 hover:text-red-600"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {(data?.items.length ?? 0) === 0 && (
          <div className="py-12 text-center text-gray-400">
            {appliedSearch ? `Không tìm thấy người dùng nào với email "${appliedSearch}"` : "Không có người dùng."}
          </div>
        )}
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="mt-6 flex items-center justify-center gap-1.5">
          <button onClick={() => setPage(p => p - 1)} disabled={page === 0} className="btn-outline p-2 disabled:opacity-40">
            <ChevronLeft className="h-4 w-4" />
          </button>
          {Array.from({ length: totalPages }, (_, i) => i)
            .filter(i => Math.abs(i - page) <= 2 || i === 0 || i === totalPages - 1)
            .reduce<(number | "...")[]>((acc, i, idx, arr) => {
              if (idx > 0 && i - (arr[idx - 1] as number) > 1) acc.push("...");
              acc.push(i);
              return acc;
            }, [])
            .map((p, i) =>
              p === "..." ? (
                <span key={`e${i}`} className="px-1 text-gray-400 text-sm">…</span>
              ) : (
                <button key={p} onClick={() => setPage(p as number)}
                  className={cn("min-w-[36px] h-9 rounded-lg text-sm font-medium transition-colors",
                    p === page ? "bg-brand-600 text-white" : "border border-gray-200 bg-white text-gray-700 hover:border-brand-400 hover:text-brand-700"
                  )}>
                  {(p as number) + 1}
                </button>
              )
            )}
          <button onClick={() => setPage(p => p + 1)} disabled={page >= totalPages - 1} className="btn-outline p-2 disabled:opacity-40">
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      )}

      {/* Modals */}
      {createOpen && (
        <CreateUserModal
          onClose={() => setCreateOpen(false)}
          onSuccess={() => { setCreateOpen(false); qc.invalidateQueries({ queryKey: ["admin-users"] }); }}
        />
      )}
      {editUser && (
        <EditUserModal
          user={editUser}
          onClose={() => setEditUser(null)}
          onSuccess={() => { setEditUser(null); qc.invalidateQueries({ queryKey: ["admin-users"] }); }}
        />
      )}
    </div>
  );
}

// ── CreateUserModal ────────────────────────────────────────────────────────────

function CreateUserModal({ onClose, onSuccess }: { onClose: () => void; onSuccess: () => void }) {
  const [form, setForm] = useState({ email: "", password: "", role: "CUSTOMER" });
  const [showPw, setShowPw] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const mut = useMutation({
    mutationFn: () => adminApi.createUser({ email: form.email, password: form.password, role: form.role }),
    onSuccess,
    onError: (e: any) => setError(e.message ?? "Có lỗi xảy ra"),
  });

  return (
    <Modal title="Thêm người dùng mới" onClose={onClose}>
      <div className="space-y-4">
        <div>
          <label className="label">Email *</label>
          <input className="input" type="email" placeholder="user@example.com"
            value={form.email} onChange={e => setForm(f => ({ ...f, email: e.target.value }))} />
        </div>
        <div>
          <label className="label">Mật khẩu * (tối thiểu 6 ký tự)</label>
          <div className="relative">
            <input className="input pr-10" type={showPw ? "text" : "password"}
              placeholder="••••••••" value={form.password}
              onChange={e => setForm(f => ({ ...f, password: e.target.value }))} />
            <button type="button" onClick={() => setShowPw(v => !v)}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600">
              {showPw ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </div>
        <div>
          <label className="label">Vai trò</label>
          <select className="input" value={form.role} onChange={e => setForm(f => ({ ...f, role: e.target.value }))}>
            <option value="CUSTOMER">Khách hàng</option>
            <option value="ADMIN">Admin</option>
          </select>
        </div>
        {error && <p className="text-sm text-red-600">{error}</p>}
        <div className="flex gap-2 pt-2">
          <button onClick={() => mut.mutate()} disabled={mut.isPending || !form.email || !form.password}
            className="btn-primary flex-1">
            {mut.isPending ? <><Spinner className="h-4 w-4" /> Đang tạo...</> : "Tạo tài khoản"}
          </button>
          <button onClick={onClose} className="btn-outline px-5">Hủy</button>
        </div>
      </div>
    </Modal>
  );
}

// ── EditUserModal ─────────────────────────────────────────────────────────────

function EditUserModal({ user, onClose, onSuccess }: { user: AdminUserSummary; onClose: () => void; onSuccess: () => void }) {
  const [form, setForm] = useState({
    email: user.email,
    role: user.role,
    status: user.status,
    newPassword: "",
  });
  const [showPw, setShowPw] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const mut = useMutation({
    mutationFn: () => adminApi.updateUser(user.id, {
      email: form.email !== user.email ? form.email : undefined,
      role: form.role !== user.role ? form.role : undefined,
      status: form.status !== user.status ? form.status : undefined,
      newPassword: form.newPassword || undefined,
    }),
    onSuccess,
    onError: (e: any) => setError(e.message ?? "Có lỗi xảy ra"),
  });

  return (
    <Modal title={`Sửa: ${user.email}`} onClose={onClose}>
      <div className="space-y-4">
        <div>
          <label className="label">Email</label>
          <input className="input" type="email" value={form.email}
            onChange={e => setForm(f => ({ ...f, email: e.target.value }))} />
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label">Vai trò</label>
            <select className="input" value={form.role}
              onChange={e => setForm(f => ({ ...f, role: e.target.value as "ADMIN" | "CUSTOMER" }))}>
              <option value="CUSTOMER">Khách hàng</option>
              <option value="ADMIN">Admin</option>
            </select>
          </div>
          <div>
            <label className="label">Trạng thái</label>
            <select className="input" value={form.status}
              onChange={e => setForm(f => ({ ...f, status: e.target.value as "ACTIVE" | "DISABLED" }))}>
              <option value="ACTIVE">Hoạt động</option>
              <option value="DISABLED">Đã khóa</option>
            </select>
          </div>
        </div>
        <div>
          <label className="label">Đặt lại mật khẩu (để trống nếu không đổi)</label>
          <div className="relative">
            <input className="input pr-10" type={showPw ? "text" : "password"}
              placeholder="Mật khẩu mới (tối thiểu 6 ký tự)"
              value={form.newPassword}
              onChange={e => setForm(f => ({ ...f, newPassword: e.target.value }))} />
            <button type="button" onClick={() => setShowPw(v => !v)}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-gray-600">
              {showPw ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
            </button>
          </div>
        </div>
        {error && <p className="text-sm text-red-600">{error}</p>}
        <div className="flex gap-2 pt-2">
          <button onClick={() => mut.mutate()} disabled={mut.isPending || !form.email}
            className="btn-primary flex-1">
            {mut.isPending ? <><Spinner className="h-4 w-4" /> Đang lưu...</> : "Lưu thay đổi"}
          </button>
          <button onClick={onClose} className="btn-outline px-5">Hủy</button>
        </div>
      </div>
    </Modal>
  );
}

// ── Modal wrapper ─────────────────────────────────────────────────────────────

function Modal({ title, onClose, children }: { title: string; onClose: () => void; children: React.ReactNode }) {
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40 backdrop-blur-sm" onClick={onClose} />
      <div className="relative w-full max-w-md rounded-2xl bg-white shadow-xl p-6">
        <div className="flex items-center justify-between mb-5">
          <h2 className="text-lg font-semibold text-gray-900">{title}</h2>
          <button onClick={onClose} className="p-1.5 rounded-lg text-gray-400 hover:text-gray-600 hover:bg-gray-100">
            <X className="h-5 w-5" />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}
