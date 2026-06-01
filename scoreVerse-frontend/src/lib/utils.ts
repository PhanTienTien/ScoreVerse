import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

export function formatPrice(amount: number, currency = "VND"): string {
  return new Intl.NumberFormat("vi-VN", {
    style: "currency",
    currency,
    maximumFractionDigits: 0,
  }).format(amount);
}

export function formatDate(iso: string): string {
  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
  }).format(new Date(iso));
}

export function formatDateTime(iso: string): string {
  return new Intl.DateTimeFormat("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  }).format(new Date(iso));
}

export function billingIntervalLabel(interval: "MONTH" | "QUARTER" | "YEAR"): string {
  const map: Record<string, string> = { MONTH: "tháng", QUARTER: "3 tháng", YEAR: "năm" };
  return map[interval] ?? interval;
}

export function orderStatusLabel(status: string): string {
  const map: Record<string, string> = {
    PENDING: "Chờ thanh toán",
    PAID: "Đã thanh toán",
    FAILED: "Thất bại",
    CANCELLED: "Đã hủy",
    REFUNDED: "Đã hoàn tiền",
  };
  return map[status] ?? status;
}

export function subscriptionStatusLabel(status: string): string {
  const map: Record<string, string> = {
    PENDING_PAYMENT: "Chờ thanh toán",
    ACTIVE: "Đang hoạt động",
    CANCELLED: "Đã hủy (còn hiệu lực)",
    EXPIRED: "Hết hạn",
  };
  return map[status] ?? status;
}

export function difficultyLabel(difficulty: string | null): string {
  if (!difficulty) return "";
  const map: Record<string, string> = {
    beginner: "Mới học",
    intermediate: "Trung cấp",
    advanced: "Nâng cao",
    expert: "Chuyên gia",
  };
  return map[difficulty.toLowerCase()] ?? difficulty;
}
