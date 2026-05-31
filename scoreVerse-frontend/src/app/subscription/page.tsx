"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useQuery } from "@tanstack/react-query";
import { Crown, Check, Headphones, Music, Zap } from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { subscriptionApi, ApiClientError } from "@/lib/api-client";
import { formatPrice, billingIntervalLabel, subscriptionStatusLabel } from "@/lib/utils";
import { PageSpinner, Spinner } from "@/components/ui/spinner";
import { ErrorMessage } from "@/components/ui/error-message";

export default function SubscriptionPage() {
  const router = useRouter();
  const { isAuthenticated } = useAuthStore();
  const [checkingOut, setCheckingOut] = useState<string | null>(null);
  const [error, setError] = useState("");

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
    if (!confirm("Bạn có chắc muốn hủy subscription? Subscription vẫn có hiệu lực đến hết kỳ.")) return;
    try {
      await subscriptionApi.cancel();
      window.location.reload();
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : "Có lỗi xảy ra.");
    }
  };

  const proFeatures = [
    "Stream toàn bộ catalog audio không giới hạn",
    "Nghe trên bất kỳ thiết bị nào",
    "Preview PDF trang đầu miễn phí",
    "Không quảng cáo",
    "Ưu tiên hỗ trợ khách hàng",
  ];

  return (
    <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6">
      {/* Hero */}
      <div className="text-center mb-12">
        <div className="inline-flex h-16 w-16 items-center justify-center rounded-2xl bg-yellow-100 mb-4">
          <Crown className="h-8 w-8 text-yellow-600" />
        </div>
        <h1 className="text-3xl font-bold text-gray-900">ScoreVerse Pro</h1>
        <p className="mt-3 text-lg text-gray-500 max-w-xl mx-auto">
          Stream toàn bộ catalog audio không giới hạn. Khám phá tất cả bản nhạc với chất lượng cao nhất.
        </p>
      </div>

      {/* Current subscription */}
      {isAuthenticated && mySubscription && (
        <div className="card p-5 mb-8 border-brand-200 bg-brand-50">
          <div className="flex items-center justify-between">
            <div>
              <p className="font-semibold text-brand-800">Subscription hiện tại: {mySubscription.planName}</p>
              <p className="text-sm text-brand-600 mt-0.5">
                Trạng thái: {subscriptionStatusLabel(mySubscription.status)}
                {mySubscription.currentPeriodEnd && ` · Đến ${new Date(mySubscription.currentPeriodEnd).toLocaleDateString("vi-VN")}`}
              </p>
              {mySubscription.cancelAtPeriodEnd && (
                <p className="text-xs text-amber-600 mt-1">Sẽ hết hạn vào cuối kỳ và không gia hạn tự động.</p>
              )}
            </div>
            {mySubscription.status === "ACTIVE" && !mySubscription.cancelAtPeriodEnd && (
              <button onClick={handleCancel} className="btn-outline text-sm text-red-600 border-red-200 hover:bg-red-50">
                Hủy subscription
              </button>
            )}
          </div>
        </div>
      )}

      {error && <div className="mb-6"><ErrorMessage message={error} /></div>}

      {/* Plans */}
      {plansLoading ? (
        <PageSpinner />
      ) : (
        <div className="grid grid-cols-1 gap-6 sm:grid-cols-2">
          {plans?.map((plan) => {
            const isYear = plan.billingInterval === "YEAR";
            const monthlyEquivalent = isYear ? Math.round(plan.priceAmount / 12) : null;

            return (
              <div key={plan.id}
                className={`card p-6 flex flex-col ${isYear ? "border-brand-400 ring-2 ring-brand-400" : ""}`}>
                {isYear && (
                  <div className="badge badge-purple self-start mb-3">Tiết kiệm nhất</div>
                )}
                <h3 className="text-lg font-bold text-gray-900">{plan.name}</h3>
                <div className="mt-2 mb-1">
                  <span className="text-3xl font-bold text-brand-700">{formatPrice(plan.priceAmount, plan.currency)}</span>
                  <span className="text-gray-400 text-sm"> / {billingIntervalLabel(plan.billingInterval)}</span>
                </div>
                {monthlyEquivalent && (
                  <p className="text-xs text-gray-400 mb-4">≈ {formatPrice(monthlyEquivalent, plan.currency)} / tháng</p>
                )}

                <ul className="space-y-2 flex-1 mb-6 mt-2">
                  {proFeatures.map((f) => (
                    <li key={f} className="flex items-start gap-2 text-sm text-gray-600">
                      <Check className="h-4 w-4 text-green-500 mt-0.5 shrink-0" />
                      {f}
                    </li>
                  ))}
                </ul>

                <button
                  onClick={() => handleCheckout(plan.code)}
                  disabled={!!checkingOut || (mySubscription?.status === "ACTIVE")}
                  className={`btn w-full py-3 ${isYear ? "btn-primary" : "btn-outline"}`}
                >
                  {checkingOut === plan.code ? (
                    <><Spinner className="h-4 w-4" /> Đang xử lý...</>
                  ) : mySubscription?.status === "ACTIVE" ? (
                    "Đang hoạt động"
                  ) : (
                    <>Đăng ký {billingIntervalLabel(plan.billingInterval)}</>
                  )}
                </button>
              </div>
            );
          })}
        </div>
      )}

      {/* Info */}
      <div className="mt-10 grid grid-cols-1 gap-4 sm:grid-cols-3 text-center text-sm text-gray-500">
        <div className="flex flex-col items-center gap-2">
          <Zap className="h-5 w-5 text-yellow-500" />
          Hủy bất cứ lúc nào
        </div>
        <div className="flex flex-col items-center gap-2">
          <Headphones className="h-5 w-5 text-brand-500" />
          Stream chất lượng cao
        </div>
        <div className="flex flex-col items-center gap-2">
          <Music className="h-5 w-5 text-green-500" />
          Toàn bộ catalog
        </div>
      </div>
    </div>
  );
}
