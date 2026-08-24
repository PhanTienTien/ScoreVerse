"use client";

import { useState, useEffect } from "react";
import { useQuery, useMutation } from "@tanstack/react-query";
import { Search, RefreshCcw, AlertTriangle, CheckCircle, X } from "lucide-react";
import { commerceApi, adminApi } from "@/lib/api-client";
import { formatPrice, formatDateTime, orderStatusLabel } from "@/lib/utils";
import { cn } from "@/lib/utils";
import { useDebounce } from "@/lib/use-debounce";
import type { OrderDetail, OrderSummary } from "@/lib/types";
import { PageSpinner } from "@/components/ui/spinner";

const STATUS_BADGE: Record<string, string> = {
  PENDING: "badge-yellow",
  PAID: "badge-green",
  FAILED: "badge-red",
  CANCELLED: "badge-gray",
  REFUNDED: "badge-purple",
};

const ORDER_TYPE_OPTIONS = [
  { value: "", label: "Tất cả loại" },
  { value: "PURCHASE", label: "Mua hàng" },
  { value: "SUBSCRIPTION", label: "Subscription" },
];

const STATUS_OPTIONS = [
  { value: "", label: "Tất cả trạng thái" },
  { value: "PENDING", label: "Chờ thanh toán" },
  { value: "PAID", label: "Đã thanh toán" },
  { value: "FAILED", label: "Thất bại" },
  { value: "CANCELLED", label: "Đã huỷ" },
  { value: "REFUNDED", label: "Đã hoàn tiền" },
];

export default function AdminOrdersPage() {
  const [listPage, setListPage] = useState(0);
  const [orderTypeFilter, setOrderTypeFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("");
  const [fromDate, setFromDate] = useState("");
  const [toDate, setToDate] = useState("");

  const debouncedFrom = useDebounce(fromDate, 400);
  const debouncedTo   = useDebounce(toDate, 400);

  // Reset to page 0 when any filter changes
  useEffect(() => { setListPage(0); }, [orderTypeFilter, statusFilter, debouncedFrom, debouncedTo]);

  const hasFilters = !!(orderTypeFilter || statusFilter || fromDate || toDate);

  const clearFilters = () => {
    setOrderTypeFilter("");
    setStatusFilter("");
    setFromDate("");
    setToDate("");
    setListPage(0);
  };

  const { data: orderList, isLoading: listLoading } = useQuery({
    queryKey: ["admin-orders-list", listPage, orderTypeFilter, statusFilter, debouncedFrom, debouncedTo],
    queryFn: () => adminApi.listAllOrders(
      listPage, 20,
      orderTypeFilter || undefined,
      statusFilter    || undefined,
      debouncedFrom   || undefined,
      debouncedTo     || undefined,
    ),
  });

  const [orderId, setOrderId] = useState("");
  const [order, setOrder] = useState<OrderDetail | null>(null);
  const [lookupError, setLookupError] = useState<string | null>(null);
  const [refundError, setRefundError] = useState<string | null>(null);
  const [refunded, setRefunded] = useState(false);
  const [confirmError, setConfirmError] = useState<string | null>(null);

  const lookupMut = useMutation({
    mutationFn: () => commerceApi.getOrder(orderId.trim()),
    onSuccess: (data) => {
      setOrder(data);
      setLookupError(null);
      setRefundError(null);
      setRefunded(false);
      setConfirmError(null);
    },
    onError: (err: any) => {
      setOrder(null);
      setLookupError(err.message ?? "Không tìm thấy đơn hàng");
    },
  });

  const refundMut = useMutation({
    mutationFn: () => adminApi.refundOrder(order!.id),
    onSuccess: (data) => {
      setOrder(data);
      setRefunded(true);
      setRefundError(null);
    },
    onError: (err: any) => setRefundError(err.message ?? "Lỗi khi hoàn tiền"),
  });

  const confirmMut = useMutation({
    mutationFn: () => adminApi.confirmPayment(order!.id),
    onSuccess: (data) => {
      setOrder(data);
      setConfirmError(null);
    },
    onError: (err: any) => setConfirmError(err.message ?? "Lỗi khi xác nhận thanh toán"),
  });

  return (
    <div className="p-8 max-w-5xl">
      <h1 className="text-2xl font-bold text-gray-900 mb-2">Quản lý đơn hàng</h1>
      <p className="text-sm text-gray-500 mb-6">
        {orderList?.totalElements ?? "..."} đơn hàng{hasFilters ? " (đang lọc)" : ""}
      </p>

      {/* Filter bar */}
      <div className="flex flex-wrap gap-2 mb-4">
        <select
          className="input text-sm w-44"
          value={orderTypeFilter}
          onChange={(e) => setOrderTypeFilter(e.target.value)}
        >
          {ORDER_TYPE_OPTIONS.map(o => <option key={o.value} value={o.value}>{o.label}</option>)}
        </select>
        <select
          className="input text-sm w-48"
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
        >
          {STATUS_OPTIONS.map(o => <option key={o.value} value={o.value}>{o.label}</option>)}
        </select>
        <div className="flex items-center gap-1.5">
          <span className="text-xs text-gray-400 shrink-0">Từ</span>
          <input
            type="date"
            className="input text-sm w-40"
            value={fromDate}
            onChange={(e) => setFromDate(e.target.value)}
          />
        </div>
        <div className="flex items-center gap-1.5">
          <span className="text-xs text-gray-400 shrink-0">Đến</span>
          <input
            type="date"
            className="input text-sm w-40"
            value={toDate}
            onChange={(e) => setToDate(e.target.value)}
          />
        </div>
        {hasFilters && (
          <button onClick={clearFilters} className="btn-outline text-sm gap-1.5">
            <X className="h-3.5 w-3.5" /> Xóa bộ lọc
          </button>
        )}
      </div>

      {/* Orders list */}
      <div className="card overflow-hidden mb-10">
        <table className="w-full text-sm">
          <thead className="border-b border-gray-200 bg-gray-50">
            <tr>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Mã đơn</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Loại</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Trạng thái</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Tổng tiền</th>
              <th className="px-4 py-3 text-left font-medium text-gray-500">Ngày tạo</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {listLoading && (
              <tr><td colSpan={5} className="px-4 py-8 text-center text-gray-400">Đang tải...</td></tr>
            )}
            {orderList?.items.map((o) => (
              <tr key={o.id} className="hover:bg-gray-50 cursor-pointer" onClick={() => setOrderId(o.id)}>
                <td className="px-4 py-3 font-mono text-xs text-gray-600">{o.orderNumber}</td>
                <td className="px-4 py-3"><span className="badge badge-gray text-[10px]">{o.orderType}</span></td>
                <td className="px-4 py-3"><span className={cn("badge text-[10px]", STATUS_BADGE[o.status] ?? "badge-gray")}>{o.status}</span></td>
                <td className="px-4 py-3 font-medium">{o.totalAmount != null ? formatPrice(o.totalAmount, o.currency) : "—"}</td>
                <td className="px-4 py-3 text-xs text-gray-400">{formatDateTime(o.createdAt)}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {(orderList?.totalPages ?? 0) > 1 && (
          <div className="flex items-center justify-center gap-3 py-3 border-t border-gray-100">
            <button onClick={() => setListPage(p => p - 1)} disabled={listPage === 0} className="btn-outline px-3 py-1 text-sm disabled:opacity-40">← Trước</button>
            <span className="text-sm text-gray-500">Trang {listPage + 1} / {orderList?.totalPages}</span>
            <button onClick={() => setListPage(p => p + 1)} disabled={listPage >= (orderList?.totalPages ?? 1) - 1} className="btn-outline px-3 py-1 text-sm disabled:opacity-40">Tiếp →</button>
          </div>
        )}
      </div>

      <h2 className="text-lg font-semibold text-gray-900 mb-4">Tra cứu & hoàn tiền</h2>

      {/* Lookup form */}
      <div className="card p-6 mb-6">
        <label className="label">Order ID (UUID)</label>
        <div className="flex gap-3 mt-1">
          <input
            className="input flex-1 font-mono text-sm"
            value={orderId}
            onChange={(e) => setOrderId(e.target.value)}
            placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
            onKeyDown={(e) => {
              if (e.key === "Enter" && orderId.trim()) lookupMut.mutate();
            }}
          />
          <button
            onClick={() => lookupMut.mutate()}
            disabled={!orderId.trim() || lookupMut.isPending}
            className="btn-primary gap-2"
          >
            {lookupMut.isPending ? (
              <RefreshCcw className="h-4 w-4 animate-spin" />
            ) : (
              <Search className="h-4 w-4" />
            )}
            Tra cứu
          </button>
        </div>
        {lookupError && (
          <p className="text-sm text-red-600 mt-2">{lookupError}</p>
        )}
      </div>

      {/* Order detail */}
      {order && (
        <div className="card p-6 space-y-5">
          <div className="flex items-start justify-between flex-wrap gap-3">
            <div>
              <p className="text-xs text-gray-400 font-mono mb-1">{order.orderNumber}</p>
              <p className="text-xs text-gray-400 font-mono">{order.id}</p>
            </div>
            <span className={`badge ${STATUS_BADGE[order.status] ?? "badge-gray"}`}>
              {orderStatusLabel(order.status)}
            </span>
          </div>

          <dl className="grid grid-cols-2 sm:grid-cols-3 gap-4 text-sm">
            <div>
              <dt className="text-xs text-gray-400 mb-0.5">Loại đơn</dt>
              <dd className="text-gray-900">{order.orderType}</dd>
            </div>
            <div>
              <dt className="text-xs text-gray-400 mb-0.5">Tổng tiền</dt>
              <dd className="font-semibold text-gray-900">
                {formatPrice(order.totalAmount, order.currency)}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-gray-400 mb-0.5">Ngày tạo</dt>
              <dd className="text-gray-900">{formatDateTime(order.createdAt)}</dd>
            </div>
            {order.paidAt && (
              <div>
                <dt className="text-xs text-gray-400 mb-0.5">Ngày thanh toán</dt>
                <dd className="text-gray-900">{formatDateTime(order.paidAt)}</dd>
              </div>
            )}
            {order.gateway && (
              <div>
                <dt className="text-xs text-gray-400 mb-0.5">Cổng thanh toán</dt>
                <dd className="text-gray-900">{order.gateway}</dd>
              </div>
            )}
          </dl>

          {/* Items */}
          {order.items.length > 0 && (
            <div>
              <h3 className="text-sm font-semibold text-gray-700 mb-2">Sản phẩm</h3>
              <div className="space-y-1.5">
                {order.items.map((item) => (
                  <div
                    key={item.id}
                    className="flex items-center justify-between rounded-lg bg-gray-50 px-3 py-2 text-sm"
                  >
                    <div className="min-w-0 mr-3">
                      <p className="font-medium text-gray-900 truncate">{item.productTitle}</p>
                      <p className="text-xs text-gray-500">{item.variantTitle} × {item.quantity}</p>
                    </div>
                    <span className="text-gray-700 shrink-0">
                      {formatPrice(item.unitPrice, order.currency)}
                    </span>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Manual payment confirmation — for orders paid via bank transfer
              (or any other out-of-band method) that never received an
              automated webhook. Cross-check the amount/orderNumber against
              your bank app before confirming. */}
          {(order.status === "PENDING" || order.status === "FAILED") && (
            <div className="border-t border-gray-100 pt-4">
              <div className="flex items-start gap-3 bg-blue-50 border border-blue-200 rounded-xl p-4 mb-4">
                <CheckCircle className="h-5 w-5 text-blue-500 shrink-0 mt-0.5" />
                <div className="text-sm">
                  <p className="font-medium text-blue-800">Xác nhận thanh toán thủ công</p>
                  <p className="text-blue-700 mt-0.5">
                    Chỉ bấm sau khi đã đối chiếu đúng số tiền và mã đơn hàng
                    ({order.orderNumber}) trên sao kê/ứng dụng ngân hàng của bạn.
                    Thao tác này sẽ cấp quyền truy cập cho khách ngay lập tức.
                  </p>
                </div>
              </div>
              <button
                onClick={() => confirmMut.mutate()}
                disabled={confirmMut.isPending}
                className="btn-primary gap-2"
              >
                <CheckCircle
                  className={`h-4 w-4 ${confirmMut.isPending ? "animate-spin" : ""}`}
                />
                {confirmMut.isPending ? "Đang xử lý..." : "Xác nhận đã thanh toán"}
              </button>
              {confirmError && (
                <p className="text-sm text-red-600 mt-2">{confirmError}</p>
              )}
            </div>
          )}

          {/* Refund section */}
          {order.status === "PAID" && !refunded && (
            <div className="border-t border-gray-100 pt-4">
              <div className="flex items-start gap-3 bg-amber-50 border border-amber-200 rounded-xl p-4 mb-4">
                <AlertTriangle className="h-5 w-5 text-amber-500 shrink-0 mt-0.5" />
                <div className="text-sm">
                  <p className="font-medium text-amber-800">Xác nhận hoàn tiền</p>
                  <p className="text-amber-700 mt-0.5">
                    Thao tác này sẽ thu hồi quyền truy cập của người dùng với các sản phẩm trong
                    đơn hàng này. Không thể hoàn tác.
                  </p>
                </div>
              </div>
              <button
                onClick={() => refundMut.mutate()}
                disabled={refundMut.isPending}
                className="btn-danger gap-2"
              >
                <RefreshCcw
                  className={`h-4 w-4 ${refundMut.isPending ? "animate-spin" : ""}`}
                />
                {refundMut.isPending ? "Đang xử lý..." : "Xác nhận hoàn tiền"}
              </button>
              {refundError && (
                <p className="text-sm text-red-600 mt-2">{refundError}</p>
              )}
            </div>
          )}

          {refunded && (
            <div className="border-t border-gray-100 pt-4">
              <p className="text-sm text-green-700 bg-green-50 rounded-lg px-4 py-3">
                Đơn hàng đã được hoàn tiền thành công. Quyền truy cập đã bị thu hồi.
              </p>
            </div>
          )}

          {order.status === "REFUNDED" && !refunded && (
            <div className="border-t border-gray-100 pt-4">
              <p className="text-sm text-gray-500">Đơn hàng này đã được hoàn tiền trước đó.</p>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
