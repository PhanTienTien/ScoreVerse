"use client";

import { useState, useCallback } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import {
  ShieldCheck, ShieldOff, UserCog, Search, X,
  Crown, ChevronLeft, ChevronRight,
} from "lucide-react";
import { adminApi } from "@/lib/api-client";
import { formatDateTime, formatDate } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";
import { cn } from "@/lib/utils";
import type { AdminUserSummary } from "@/lib/types";

const SUB_STATUS_LABEL: Record<string, string> = {
  ACTIVE:          "Đang hoạt động",
  CANCELLED:       "Đã hủy (còn hiệu lực)",
  EXPIRED:         "Đã hết hạn",
  PENDING_PAYMENT: "Chờ thanh toán",
};

export default function AdminUsersPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [appliedSearch, setAppliedSearch] = useState("");

  const applySearch = useCallback(() => {
    setPage(0);
    setAppliedSearch(search);
  }, [search]);

  const clearSearch = () => {
    setSearch("");
    setAppliedSearch("");
    setPage(0);
  };

  const { data, isLoading } = useQuery({
    queryKey: ["admin-users", page, appliedSearch],
    queryFn: () => adminApi.listUsers(page, 20, appliedSearch || undefined),
  });

  const statusMut = useMutation({
    mutationFn: ({ id, status }: { id: string; status: "ACTIVE" | "DISABLED" }) =>
      adminApi.updateUserStatus(id, status),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["admin-users"] }),
  });

  const roleMut = useMutation({
    mutationFn: ({ id, role }: { id: string; role: "ADMIN" | "CUSTOMER" }) =>
      adminApi.updateUserRole(id, role),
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
            {data?.totalElements ?? 0} tài khoản
            {appliedSearch && ` — tìm kiếm "${appliedSearch}"`}
          </p>
        </div>
        {/* Stats chips */}
        <div className="flex gap-3">
          <div className="text-center px-4 py-2 rounded-xl bg-green-50 border border-green-100">
            <p className="text-lg font-bold text-green-700">
              {data?.items.filter(u => u.hasPro).length ?? 0}
            </p>
            <p className="text-[11px] text-green-600">Đang dùng Pro</p>
          </div>
          <div className="text-center px-4 py-2 rounded-xl bg-red-50 border border-red-100">
            <p className="text-lg font-bold text-red-700">
              {data?.items.filter(u => u.status === "DISABLED").length ?? 0}
            </p>
            <p className="text-[11px] text-red-600">Đã khóa</p>
          </div>
        </div>
      </div>

      {/* Search bar */}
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
                <th className="px-4 py-3 text-left font-medium text-gray-500 whitespace-nowrap">Email</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500 whitespace-nowrap">Vai trò</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500 whitespace-nowrap">Tài khoản</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500 whitespace-nowrap">Gói Pro</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500 whitespace-nowrap">Hết hạn Pro</th>
                <th className="px-4 py-3 text-left font-medium text-gray-500 whitespace-nowrap">Ngày đăng ký</th>
                <th className="px-4 py-3 text-right font-medium text-gray-500 whitespace-nowrap">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100">
              {data?.items.map((user) => (
                <UserRow
                  key={user.id}
                  user={user}
                  onToggleStatus={() => {
                    const next = user.status === "ACTIVE" ? "DISABLED" : "ACTIVE";
                    if (confirm(`${next === "DISABLED" ? "Khóa" : "Mở khóa"} tài khoản ${user.email}?`))
                      statusMut.mutate({ id: user.id, status: next });
                  }}
                  onToggleRole={() => {
                    const next = user.role === "ADMIN" ? "CUSTOMER" : "ADMIN";
                    if (confirm(`Đổi vai trò ${user.email} thành ${next}?`))
                      roleMut.mutate({ id: user.id, role: next });
                  }}
                  mutating={statusMut.isPending || roleMut.isPending}
                />
              ))}
            </tbody>
          </table>
        </div>

        {(data?.items.length ?? 0) === 0 && (
          <div className="py-12 text-center text-gray-400">
            {appliedSearch ? `Không tìm thấy người dùng nào có email chứa "${appliedSearch}"` : "Không có người dùng."}
          </div>
        )}
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="mt-6 flex items-center justify-center gap-1.5">
          <button onClick={() => setPage(p => p - 1)} disabled={page === 0}
            className="btn-outline p-2 disabled:opacity-40">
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
                    p === page
                      ? "bg-brand-600 text-white"
                      : "border border-gray-200 bg-white text-gray-700 hover:border-brand-400 hover:text-brand-700"
                  )}>
                  {(p as number) + 1}
                </button>
              )
            )}
          <button onClick={() => setPage(p => p + 1)} disabled={page >= totalPages - 1}
            className="btn-outline p-2 disabled:opacity-40">
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      )}
    </div>
  );
}

// ── UserRow ──────────────────────────────────────────────────────────────────

function UserRow({ user, onToggleStatus, onToggleRole, mutating }: {
  user: AdminUserSummary;
  onToggleStatus: () => void;
  onToggleRole: () => void;
  mutating: boolean;
}) {
  return (
    <tr className="hover:bg-gray-50 transition-colors">
      {/* Email */}
      <td className="px-4 py-3">
        <p className="font-medium text-gray-900">{user.email}</p>
      </td>

      {/* Role */}
      <td className="px-4 py-3">
        <span className={cn("badge text-[10px]",
          user.role === "ADMIN" ? "badge-purple" : "badge-gray")}>
          {user.role === "ADMIN" ? "Admin" : "Khách hàng"}
        </span>
      </td>

      {/* Account status */}
      <td className="px-4 py-3">
        <span className={cn("badge text-[10px]",
          user.status === "ACTIVE" ? "badge-green" : "badge-red")}>
          {user.status === "ACTIVE" ? "Hoạt động" : "Đã khóa"}
        </span>
      </td>

      {/* Pro subscription */}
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

      {/* Subscription end date */}
      <td className="px-4 py-3 text-xs text-gray-500">
        {user.subscriptionEnd ? formatDate(user.subscriptionEnd) : "—"}
      </td>

      {/* Registration date */}
      <td className="px-4 py-3 text-xs text-gray-400 whitespace-nowrap">
        {formatDateTime(user.createdAt)}
      </td>

      {/* Actions */}
      <td className="px-4 py-3">
        <div className="flex items-center justify-end gap-1">
          <button
            onClick={onToggleStatus}
            disabled={mutating}
            title={user.status === "ACTIVE" ? "Khóa tài khoản" : "Mở khóa tài khoản"}
            className={cn("btn-ghost p-1.5",
              user.status === "ACTIVE"
                ? "text-gray-500 hover:text-red-600"
                : "text-gray-400 hover:text-green-600"
            )}
          >
            {user.status === "ACTIVE"
              ? <ShieldOff className="h-4 w-4" />
              : <ShieldCheck className="h-4 w-4" />}
          </button>
          <button
            onClick={onToggleRole}
            disabled={mutating}
            title={`Đổi vai trò thành ${user.role === "ADMIN" ? "CUSTOMER" : "ADMIN"}`}
            className="btn-ghost p-1.5 text-gray-500 hover:text-brand-700"
          >
            <UserCog className="h-4 w-4" />
          </button>
        </div>
      </td>
    </tr>
  );
}
