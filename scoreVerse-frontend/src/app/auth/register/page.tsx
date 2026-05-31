"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { Music, Eye, EyeOff, CheckCircle } from "lucide-react";
import { useAuthStore } from "@/store/auth";
import { useCartStore } from "@/store/cart";
import { ApiClientError } from "@/lib/api-client";
import { ErrorMessage } from "@/components/ui/error-message";
import { Spinner } from "@/components/ui/spinner";

export default function RegisterPage() {
  const router = useRouter();
  const register = useAuthStore((s) => s.register);
  const fetchCart = useCartStore((s) => s.fetchCart);

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [showPass, setShowPass] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const passwordOk = password.length >= 8;
  const confirmOk = password === confirm && confirm.length > 0;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!confirmOk) { setError("Mật khẩu không khớp."); return; }
    setError("");
    setLoading(true);
    try {
      await register(email, password);
      await fetchCart();
      router.push("/catalog");
    } catch (err) {
      setError(err instanceof ApiClientError ? err.message : "Có lỗi xảy ra.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-[calc(100vh-4rem)] items-center justify-center bg-gray-50 px-4 py-12">
      <div className="w-full max-w-md">
        <div className="card p-8">
          <div className="flex flex-col items-center mb-8">
            <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-brand-100 mb-3">
              <Music className="h-6 w-6 text-brand-700" />
            </div>
            <h1 className="text-2xl font-bold text-gray-900">Tạo tài khoản</h1>
            <p className="text-sm text-gray-500 mt-1">Miễn phí, không cần thẻ tín dụng</p>
          </div>

          {error && <ErrorMessage message={error} />}

          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <div>
              <label className="label" htmlFor="email">Email</label>
              <input
                id="email"
                type="email"
                className="input"
                placeholder="your@email.com"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
            <div>
              <label className="label" htmlFor="password">Mật khẩu</label>
              <div className="relative">
                <input
                  id="password"
                  type={showPass ? "text" : "password"}
                  className="input pr-10"
                  placeholder="Tối thiểu 8 ký tự"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <button type="button" onClick={() => setShowPass((s) => !s)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400">
                  {showPass ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                </button>
              </div>
              {password.length > 0 && (
                <p className={`mt-1 text-xs flex items-center gap-1 ${passwordOk ? "text-green-600" : "text-red-500"}`}>
                  <CheckCircle className="h-3 w-3" />
                  {passwordOk ? "Đủ độ dài" : "Cần ít nhất 8 ký tự"}
                </p>
              )}
            </div>
            <div>
              <label className="label" htmlFor="confirm">Xác nhận mật khẩu</label>
              <input
                id="confirm"
                type={showPass ? "text" : "password"}
                className="input"
                placeholder="Nhập lại mật khẩu"
                value={confirm}
                onChange={(e) => setConfirm(e.target.value)}
                required
              />
              {confirm.length > 0 && (
                <p className={`mt-1 text-xs flex items-center gap-1 ${confirmOk ? "text-green-600" : "text-red-500"}`}>
                  <CheckCircle className="h-3 w-3" />
                  {confirmOk ? "Mật khẩu khớp" : "Mật khẩu không khớp"}
                </p>
              )}
            </div>
            <button type="submit" disabled={loading || !passwordOk} className="btn-primary w-full py-2.5">
              {loading ? <Spinner className="h-4 w-4" /> : "Đăng ký"}
            </button>
          </form>

          <p className="mt-6 text-center text-sm text-gray-500">
            Đã có tài khoản?{" "}
            <Link href="/auth/login" className="font-medium text-brand-700 hover:text-brand-800">
              Đăng nhập
            </Link>
          </p>
        </div>
      </div>
    </div>
  );
}
