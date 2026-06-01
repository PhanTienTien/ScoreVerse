"use client";

import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { ShieldCheck, ShieldOff, UserCog } from "lucide-react";
import { adminApi } from "@/lib/api-client";
import { formatDateTime } from "@/lib/utils";
import { PageSpinner } from "@/components/ui/spinner";
import { cn } from "@/lib/utils";

const ROLE_BADGE: Record<string, string> = {
  ADMIN: "badge-purple",
  CUSTOMER: "badge-gray",
};

export default function AdminUsersPage() {
  const qc = useQueryClient();
  const [page, setPage] = useState(0);

  const { data, isLoading } = useQuery({
    queryKey: ["admin-users", page],
    queryFn: () => adminApi.listUsers(page, 20),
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

  return (
    <div className="p-8">
      <div className="mb-6">
        <h1 className="text-2xl font-bold text-gray-900">Người dùng</h1>
        <p className="text-sm text-gray-500 mt-1">{data?.totalElements ?? 0} tài khoản</p>
      </div>

      <div className="card overflow-hidden">
        <table className="w-full text-sm">
          <thead className="border-b border-gray-200 bg-gray-50">
            <tr>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Email</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Vai trò</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Trạng thái</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Ngày tạo</th>
              <th className="px-4 py-3 text-right font-medium text-gray-500">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {data?.items.map((user) => (
              <tr key={user.id} className="hover:bg-gray-50">
                <td className="px-4 py-3 font-medium text-gray-900">{user.email}</td>
                <td className="px-4 py-3">
                  <span className={cn("badge text-[10px]", ROLE_BADGE[user.role] ?? "badge-gray")}>
                    {user.role}
                  </span>
                </td>
                <td className="px-4 py-3">
                  <span className={cn("badge text-[10px]", user.status === "ACTIVE" ? "badge-green" : "badge-red")}>
                    {user.status === "ACTIVE" ? "Hoạt động" : "Đã khóa"}
                  </span>
                </td>
                <td className="px-4 py-3 text-xs text-gray-400">{formatDateTime(user.createdAt)}</td>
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
                      className={cn(
                        "btn-ghost p-1.5",
                        user.status === "ACTIVE" ? "text-gray-500 hover:text-red-600" : "text-gray-400 hover:text-green-600"
                      )}
                    >
                      {user.status === "ACTIVE" ? <ShieldOff className="h-4 w-4" /> : <ShieldCheck className="h-4 w-4" />}
                    </button>
                    <button
                      onClick={() => {
                        const next = user.role === "ADMIN" ? "CUSTOMER" : "ADMIN";
                        if (confirm(`Đổi vai trò ${user.email} thành ${next}?`))
                          roleMut.mutate({ id: user.id, role: next });
                      }}
                      disabled={roleMut.isPending}
                      title="Đổi vai trò"
                      className="btn-ghost p-1.5 text-gray-500 hover:text-brand-700"
                    >
                      <UserCog className="h-4 w-4" />
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {(data?.items.length ?? 0) === 0 && (
          <div className="py-12 text-center text-gray-400">Không có người dùng.</div>
        )}
      </div>

      {(data?.totalPages ?? 0) > 1 && (
        <div className="mt-6 flex items-center justify-center gap-2">
          <button onClick={() => setPage(p => p - 1)} disabled={page === 0} className="btn-outline px-4 disabled:opacity-40">← Trước</button>
          <span className="text-sm text-gray-500">Trang {page + 1} / {data?.totalPages}</span>
          <button onClick={() => setPage(p => p + 1)} disabled={page >= (data?.totalPages ?? 1) - 1} className="btn-outline px-4 disabled:opacity-40">Tiếp →</button>
        </div>
      )}
    </div>
  );
}
