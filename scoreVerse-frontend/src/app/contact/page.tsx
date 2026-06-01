"use client";

import { useState } from "react";
import {
  Mail, Phone, MapPin, Clock, Send, CheckCircle2,
  Music, MessageSquare, Facebook, Youtube,
} from "lucide-react";

interface FormState {
  name: string;
  email: string;
  subject: string;
  message: string;
}

const SUBJECTS = [
  "Hỗ trợ kỹ thuật",
  "Vấn đề thanh toán",
  "Hợp tác nhạc sĩ / Bán nhạc",
  "Báo cáo lỗi",
  "Yêu cầu bản nhạc",
  "Khác",
];

export default function ContactPage() {
  const [form, setForm]       = useState<FormState>({ name: "", email: "", subject: "", message: "" });
  const [errors, setErrors]   = useState<Partial<FormState>>({});
  const [submitting, setSubmitting] = useState(false);
  const [submitted, setSubmitted]   = useState(false);

  const validate = (): boolean => {
    const e: Partial<FormState> = {};
    if (!form.name.trim())    e.name    = "Vui lòng nhập họ tên";
    if (!form.email.trim())   e.email   = "Vui lòng nhập email";
    else if (!/\S+@\S+\.\S+/.test(form.email)) e.email = "Email không hợp lệ";
    if (!form.subject)        e.subject = "Vui lòng chọn chủ đề";
    if (!form.message.trim()) e.message = "Vui lòng nhập nội dung";
    else if (form.message.trim().length < 10) e.message = "Nội dung tối thiểu 10 ký tự";
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!validate()) return;
    setSubmitting(true);
    // Simulated submission delay (no email backend in dev)
    await new Promise(r => setTimeout(r, 1200));
    setSubmitting(false);
    setSubmitted(true);
  };

  const field = (key: keyof FormState, value: string) =>
    setForm(f => ({ ...f, [key]: value }));

  return (
    <div className="min-h-screen bg-gradient-to-b from-brand-50/40 to-white">
      <div className="mx-auto max-w-6xl px-4 py-14 sm:px-6">

        {/* Header */}
        <div className="text-center mb-14">
          <div className="inline-flex h-16 w-16 items-center justify-center rounded-2xl bg-brand-100 mb-4">
            <MessageSquare className="h-8 w-8 text-brand-600" />
          </div>
          <h1 className="text-3xl font-extrabold text-gray-900">Liên hệ với chúng tôi</h1>
          <p className="mt-3 text-gray-500 max-w-lg mx-auto">
            Bạn có câu hỏi về bản nhạc, thanh toán hoặc muốn hợp tác? Hãy gửi tin nhắn — chúng tôi trả lời trong vòng 24 giờ.
          </p>
        </div>

        <div className="grid grid-cols-1 gap-10 lg:grid-cols-5">

          {/* ── Contact info ── */}
          <div className="lg:col-span-2 space-y-5">

            <InfoCard icon={<Mail className="h-5 w-5 text-brand-600" />} title="Email">
              <a href="mailto:support@scoreverse.vn" className="text-brand-700 hover:underline">
                support@scoreverse.vn
              </a>
              <p className="text-xs text-gray-400 mt-0.5">Phản hồi trong 24 giờ làm việc</p>
            </InfoCard>

            <InfoCard icon={<Phone className="h-5 w-5 text-brand-600" />} title="Điện thoại">
              <a href="tel:+84000000000" className="text-gray-700 hover:text-brand-700">
                +84 (0) 000 000 000
              </a>
              <p className="text-xs text-gray-400 mt-0.5">Thứ Hai – Thứ Sáu</p>
            </InfoCard>

            <InfoCard icon={<MapPin className="h-5 w-5 text-brand-600" />} title="Địa chỉ">
              <p className="text-gray-700">Hà Nội, Việt Nam</p>
            </InfoCard>

            <InfoCard icon={<Clock className="h-5 w-5 text-brand-600" />} title="Giờ làm việc">
              <p className="text-gray-700">08:00 – 18:00 (T2 – T6)</p>
              <p className="text-xs text-gray-400 mt-0.5">Nghỉ Thứ Bảy, Chủ Nhật & lễ</p>
            </InfoCard>

            {/* Social */}
            <div className="card p-5">
              <p className="text-xs font-semibold uppercase tracking-wider text-gray-400 mb-3">Theo dõi chúng tôi</p>
              <div className="flex gap-3">
                <a href="#" className="flex items-center gap-2 rounded-lg border border-gray-200 px-3 py-2 text-sm text-gray-600 hover:border-brand-400 hover:text-brand-700 transition-colors">
                  <Facebook className="h-4 w-4" /> Facebook
                </a>
                <a href="#" className="flex items-center gap-2 rounded-lg border border-gray-200 px-3 py-2 text-sm text-gray-600 hover:border-brand-400 hover:text-brand-700 transition-colors">
                  <Youtube className="h-4 w-4" /> YouTube
                </a>
                <a href="#" className="flex items-center gap-2 rounded-lg border border-gray-200 px-3 py-2 text-sm text-gray-600 hover:border-brand-400 hover:text-brand-700 transition-colors">
                  <Music className="h-4 w-4" /> TikTok
                </a>
              </div>
            </div>
          </div>

          {/* ── Contact form ── */}
          <div className="lg:col-span-3">
            <div className="card p-8">
              {submitted ? (
                <div className="flex flex-col items-center justify-center py-12 text-center">
                  <CheckCircle2 className="h-16 w-16 text-green-500 mb-4" />
                  <h2 className="text-xl font-bold text-gray-900 mb-2">Gửi thành công!</h2>
                  <p className="text-gray-500 max-w-sm">
                    Cảm ơn bạn đã liên hệ. Chúng tôi sẽ phản hồi qua email{" "}
                    <strong>{form.email}</strong> trong thời gian sớm nhất.
                  </p>
                  <button
                    onClick={() => { setSubmitted(false); setForm({ name: "", email: "", subject: "", message: "" }); }}
                    className="btn-outline mt-6"
                  >
                    Gửi tin nhắn khác
                  </button>
                </div>
              ) : (
                <form onSubmit={handleSubmit} noValidate className="space-y-5">
                  <h2 className="text-lg font-semibold text-gray-900 mb-1">Gửi tin nhắn</h2>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                      <label className="label">Họ và tên *</label>
                      <input
                        className={`input ${errors.name ? "border-red-400 focus:ring-red-300" : ""}`}
                        placeholder="Nguyễn Văn A"
                        value={form.name}
                        onChange={e => field("name", e.target.value)}
                      />
                      {errors.name && <p className="mt-1 text-xs text-red-500">{errors.name}</p>}
                    </div>
                    <div>
                      <label className="label">Email *</label>
                      <input
                        type="email"
                        className={`input ${errors.email ? "border-red-400 focus:ring-red-300" : ""}`}
                        placeholder="email@example.com"
                        value={form.email}
                        onChange={e => field("email", e.target.value)}
                      />
                      {errors.email && <p className="mt-1 text-xs text-red-500">{errors.email}</p>}
                    </div>
                  </div>

                  <div>
                    <label className="label">Chủ đề *</label>
                    <select
                      className={`input ${errors.subject ? "border-red-400 focus:ring-red-300" : ""}`}
                      value={form.subject}
                      onChange={e => field("subject", e.target.value)}
                    >
                      <option value="">— Chọn chủ đề —</option>
                      {SUBJECTS.map(s => <option key={s} value={s}>{s}</option>)}
                    </select>
                    {errors.subject && <p className="mt-1 text-xs text-red-500">{errors.subject}</p>}
                  </div>

                  <div>
                    <label className="label">Nội dung *</label>
                    <textarea
                      rows={6}
                      className={`input resize-none ${errors.message ? "border-red-400 focus:ring-red-300" : ""}`}
                      placeholder="Mô tả chi tiết vấn đề hoặc câu hỏi của bạn..."
                      value={form.message}
                      onChange={e => field("message", e.target.value)}
                    />
                    <div className="flex justify-between mt-1">
                      {errors.message
                        ? <p className="text-xs text-red-500">{errors.message}</p>
                        : <span />}
                      <p className="text-xs text-gray-400">{form.message.length} ký tự</p>
                    </div>
                  </div>

                  <button
                    type="submit"
                    disabled={submitting}
                    className="btn-primary w-full py-3 gap-2"
                  >
                    {submitting ? (
                      <>
                        <svg className="h-4 w-4 animate-spin" viewBox="0 0 24 24" fill="none">
                          <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
                          <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v8H4z" />
                        </svg>
                        Đang gửi...
                      </>
                    ) : (
                      <><Send className="h-4 w-4" /> Gửi tin nhắn</>
                    )}
                  </button>
                </form>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

function InfoCard({ icon, title, children }: {
  icon: React.ReactNode;
  title: string;
  children: React.ReactNode;
}) {
  return (
    <div className="card p-5 flex items-start gap-4">
      <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand-50 border border-brand-100">
        {icon}
      </div>
      <div>
        <p className="text-xs font-semibold uppercase tracking-wider text-gray-400 mb-1">{title}</p>
        {children}
      </div>
    </div>
  );
}
