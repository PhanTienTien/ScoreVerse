"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import {
  Crown,
  Check,
  Headphones,
  Music,
  ShieldCheck,
  Sparkles,
  CalendarDays,
  BadgeCheck,
  X,
} from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { subscriptionApi, ApiClientError } from "@/lib/api-client";
import { formatPrice, billingIntervalLabel, subscriptionStatusLabel } from "@/lib/utils";
import { PageSpinner, Spinner } from "@/components/ui/spinner";
import { ErrorMessage } from "@/components/ui/error-message";
import { cn } from "@/lib/utils";

const INTERVAL_MONTHS: Record<string, number> = { MONTH: 1, QUARTER: 3, YEAR: 12 };
const INTERVAL_ORDER: Record<string, number>  = { MONTH: 0, QUARTER: 1, YEAR: 2 };

const INTERVAL_HEADER: Record<string, string> = {
  MONTH:   "Hàng tháng",
  QUARTER: "3 tháng",
  YEAR:    "Hàng năm",
};

const INTERVAL_BTN: Record<string, string> = {
  MONTH:   "Đăng ký theo tháng",
  QUARTER: "Đăng ký 3 tháng",
  YEAR:    "Đăng ký theo năm",
};

export default function SubscriptionPage() {
  const router = useRouter();
  const { isAuthenticated } = useAuthStore();
  const [checkingOut, setCheckingOut] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [cancelConfirm, setCancelConfirm] = useState(false);
  const [cancelling, setCancelling] = useState(false);

  const { data: plans, isLoading: plansLoading } = useQuery({
    queryKey: ["subscription-plans"],
    queryFn: subscriptionApi.listPlans,
  });

  const { data: mySubscription } = useQuery({
    queryKey: ["my-subscription"],
    queryFn: subscriptionApi.mySubscription,
    enabled: isAuthenticated,
    retry: false,
  });

  const sortedPlans = plans
    ? [...plans].sort(
        (a, b) =>
          (INTERVAL_ORDER[a.billingInterval] ?? 99) -
          (INTERVAL_ORDER[b.billingInterval] ?? 99)
      )
    : [];

  const monthlyPlan = plans?.find((p) => p.billingInterval === "MONTH");

  const handleCheckout = async (planCode: string) => {
    if (!isAuthenticated) { router.push("/auth/login"); return; }
    setError("");
    setCheckingOut(planCode);
    try {
      const res = await subscriptionApi.checkout(planCode);
      window.location.href = res.paymentUrl;
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : "Có lỗi xảy ra.");
      setCheckingOut(null);
    }
  };

  const handleCancel = async () => {
    setCancelling(true);
    try {
      await subscriptionApi.cancel();
      window.location.reload();
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : "Có lỗi xảy ra.");
      setCancelConfirm(false);
      setCancelling(false);
    }
  };

  const proFeatures = [
    { icon: Headphones, text: "Stream toàn bộ catalog audio không giới hạn" },
    { icon: Music,      text: "Nghe trên bất kỳ thiết bị nào" },
    { icon: BadgeCheck, text: "Tải xuống bản nhạc PDF để đọc offline" },
    { icon: ShieldCheck, text: "Không quảng cáo" },
    { icon: Sparkles,   text: "Ưu tiên hỗ trợ khách hàng" },
  ];

  const isActive = mySubscription?.status === "ACTIVE";

  return (
    <div className="min-h-screen bg-gradient-to-b from-brand-50/60 to-white">
      <div className="mx-auto max-w-5xl px-4 py-14 sm:px-6">

        {/* ── Hero ── */}
        <div className="text-center mb-14">
          <div className="inline-flex h-20 w-20 items-center justify-center rounded-2xl bg-gradient-to-br from-yellow-400 to-yellow-600 shadow-lg mb-5">
            <Crown className="h-10 w-10 text-white" />
          </div>
          <h1 className="text-4xl font-extrabold text-gray-900 tracking-tight">
            ScoreVerse <span className="text-brand-600">Pro</span>
          </h1>
          <p className="mt-3 text-lg text-gray-500 max-w-lg mx-auto leading-relaxed">
            Trải nghiệm toàn bộ kho bản nhạc và audio chất lượng cao — không giới hạn, không quảng cáo.
          </p>
        </div>

        {/* ── Active subscription banner ── */}
        {isAuthenticated && mySubscription && (
          <div className="mb-10 rounded-2xl border border-brand-200 bg-white shadow-sm overflow-hidden">
            <div className="bg-gradient-to-r from-brand-600 to-brand-500 px-6 py-3 flex items-center gap-2">
              <BadgeCheck className="h-4 w-4 text-white/90" />
              <span className="text-sm font-semibold text-white">Gói đang hoạt động</span>
            </div>
            <div className="px-6 py-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
              <div className="space-y-1">
                <p className="font-bold text-gray-900 text-lg">{mySubscription.planName}</p>
                <p className="text-sm text-gray-500">
                  Trạng thái:{" "}
                  <span className={cn(
                    "font-medium",
                    mySubscription.status === "ACTIVE" ? "text-green-600" : "text-amber-600"
                  )}>
                    {subscriptionStatusLabel(mySubscription.status)}
                  </span>
                  {mySubscription.currentPeriodEnd && (
                    <span className="ml-2 inline-flex items-center gap-1 text-gray-400">
                      <CalendarDays className="h-3.5 w-3.5" />
                      Đến {new Date(mySubscription.currentPeriodEnd).toLocaleDateString("vi-VN")}
                    </span>
                  )}
                </p>
                {mySubscription.cancelAtPeriodEnd && (
                  <p className="text-xs text-amber-600 bg-amber-50 inline-block px-2 py-0.5 rounded-full border border-amber-200 mt-1">
                    Sẽ không gia hạn tự động sau kỳ này
                  </p>
                )}
              </div>
              {isActive && !mySubscription.cancelAtPeriodEnd && (
                <button
                  onClick={() => setCancelConfirm(true)}
                  className="btn-outline text-sm text-red-600 border-red-200 hover:bg-red-50 shrink-0"
                >
                  Hủy gói
                </button>
              )}
            </div>
          </div>
        )}

        {error && <div className="mb-6"><ErrorMessage message={error} /></div>}

        {/* ── Cancel confirm modal ── */}
        {cancelConfirm && (
          <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm px-4">
            <div className="bg-white rounded-2xl shadow-2xl max-w-sm w-full p-6">
              <div className="flex items-start justify-between mb-4">
                <h2 className="text-lg font-bold text-gray-900">Hủy gói Pro?</h2>
                <button onClick={() => setCancelConfirm(false)} className="text-gray-400 hover:text-gray-600 -mt-0.5">
                  <X className="h-5 w-5" />
                </button>
              </div>
              <p className="text-sm text-gray-500 mb-6">
                Gói của bạn vẫn có hiệu lực đến hết kỳ thanh toán. Sau đó sẽ không gia hạn tự động.
              </p>
              <div className="flex gap-3">
                <button
                  onClick={() => setCancelConfirm(false)}
                  className="btn-secondary flex-1"
                  disabled={cancelling}
                >
                  Giữ gói
                </button>
                <button
                  onClick={handleCancel}
                  disabled={cancelling}
                  className="btn-danger flex-1"
                >
                  {cancelling ? <><Spinner className="h-4 w-4" /> Đang hủy...</> : "Xác nhận hủy"}
                </button>
              </div>
            </div>
          </div>
        )}

        {/* ── Plans ── */}
        {plansLoading ? (
          <PageSpinner />
        ) : (
          <div className="grid grid-cols-1 gap-5 sm:grid-cols-3 items-start">
            {sortedPlans.map((plan) => {
              const months = INTERVAL_MONTHS[plan.billingInterval] ?? 1;
              const isYear = plan.billingInterval === "YEAR";
              const monthlyEq = plan.billingInterval !== "MONTH"
                ? Math.round(plan.priceAmount / months)
                : null;
              const savingsPct = monthlyPlan && plan.billingInterval !== "MONTH"
                ? Math.round((1 - plan.priceAmount / (monthlyPlan.priceAmount * months)) * 100)
                : null;

              return (
                <div
                  key={plan.id}
                  className={cn(
                    "card flex flex-col p-6 transition-shadow hover:shadow-md",
                    isYear
                      ? "border-brand-400 ring-2 ring-brand-400 relative"
                      : "border-gray-200"
                  )}
                >
                  {/* Popular badge */}
                  {isYear && (
                    <div className="absolute -top-3.5 left-1/2 -translate-x-1/2">
                      <span className="inline-flex items-center gap-1 bg-brand-600 text-white text-xs font-bold px-4 py-1 rounded-full shadow whitespace-nowrap">
                        <Sparkles className="h-3 w-3" /> Phổ biến nhất
                      </span>
                    </div>
                  )}

                  {/* Header */}
                  <div className="mb-4">
                    <p className="text-xs font-semibold uppercase tracking-widest text-gray-400 mb-1">
                      {INTERVAL_HEADER[plan.billingInterval] ?? plan.billingInterval}
                    </p>
                    <div className="flex items-end gap-1.5 mt-1">
                      <span className="text-3xl font-extrabold text-gray-900">
                        {formatPrice(plan.priceAmount, plan.currency)}
                      </span>
                      <span className="text-gray-400 text-sm pb-1">/ {billingIntervalLabel(plan.billingInterval)}</span>
                    </div>
                    {monthlyEq && (
                      <p className="text-xs text-gray-400 mt-1">
                        ≈ {formatPrice(monthlyEq, plan.currency)} / tháng
                      </p>
                    )}
                    {savingsPct && savingsPct > 0 && (
                      <span className="inline-block mt-2 bg-green-100 text-green-700 text-xs font-semibold px-2.5 py-0.5 rounded-full">
                        Tiết kiệm {savingsPct}%
                      </span>
                    )}
                  </div>

                  {/* Features */}
                  <ul className="space-y-2.5 flex-1 mb-6 border-t border-gray-100 pt-4">
                    {proFeatures.map(({ icon: Icon, text }) => (
                      <li key={text} className="flex items-start gap-2.5 text-sm text-gray-600">
                        <span className="mt-0.5 flex h-4.5 w-4.5 shrink-0 items-center justify-center rounded-full bg-green-50">
                          <Check className="h-3 w-3 text-green-600" />
                        </span>
                        {text}
                      </li>
                    ))}
                  </ul>

                  {/* CTA */}
                  <button
                    onClick={() => handleCheckout(plan.code)}
                    disabled={!!checkingOut || isActive}
                    className={cn(
                      "btn w-full py-2.5 text-sm font-semibold",
                      isYear ? "btn-primary" : "btn-outline"
                    )}
                  >
                    {checkingOut === plan.code ? (
                      <><Spinner className="h-4 w-4" /> Đang chuyển hướng...</>
                    ) : isActive ? (
                      <><BadgeCheck className="h-4 w-4" /> Đang hoạt động</>
                    ) : (
                      INTERVAL_BTN[plan.billingInterval] ?? "Đăng ký"
                    )}
                  </button>

                  {!isAuthenticated && (
                    <p className="text-xs text-center text-gray-400 mt-2">
                      Cần đăng nhập để thanh toán
                    </p>
                  )}
                </div>
              );
            })}
          </div>
        )}

        {/* ── Trust strip ── */}
        <div className="mt-12 flex flex-col sm:flex-row items-center justify-center gap-6 sm:gap-10 text-sm text-gray-400">
          <div className="flex items-center gap-2">
            <ShieldCheck className="h-4 w-4 text-green-500" />
            Thanh toán bảo mật qua VNPay
          </div>
          <div className="flex items-center gap-2">
            <CalendarDays className="h-4 w-4 text-brand-400" />
            Hủy bất cứ lúc nào
          </div>
          <div className="flex items-center gap-2">
            <Music className="h-4 w-4 text-purple-400" />
            Truy cập ngay sau thanh toán
          </div>
        </div>
      </div>
    </div>
  );
}
