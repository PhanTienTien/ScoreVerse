import Link from "next/link";
import { Music, Download, Headphones, Crown, ArrowRight, Star } from "lucide-react";

export default function HomePage() {
  return (
    <div className="flex flex-col">
      {/* Hero */}
      <section className="relative overflow-hidden bg-gradient-to-br from-brand-950 via-brand-800 to-purple-900 py-24 text-white">
        <div className="absolute inset-0 opacity-10"
          style={{ backgroundImage: "url(\"data:image/svg+xml,%3Csvg width='60' height='60' viewBox='0 0 60 60' xmlns='http://www.w3.org/2000/svg'%3E%3Cg fill='none' fill-rule='evenodd'%3E%3Cg fill='%23ffffff' fill-opacity='1'%3E%3Cpath d='M36 34v-4h-2v4h-4v2h4v4h2v-4h4v-2h-4zm0-30V0h-2v4h-4v2h4v4h2V6h4V4h-4zM6 34v-4H4v4H0v2h4v4h2v-4h4v-2H6zM6 4V0H4v4H0v2h4v4h2V6h4V4H6z'/%3E%3C/g%3E%3C/g%3E%3C/svg%3E\")" }}
        />
        <div className="relative mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="mx-auto max-w-3xl text-center">
            <div className="mb-4 inline-flex items-center gap-2 rounded-full bg-white/10 px-4 py-1.5 text-sm font-medium backdrop-blur">
              <Music className="h-4 w-4" />
              Nền tảng nhạc bản số Việt Nam
            </div>
            <h1 className="text-4xl font-bold tracking-tight sm:text-6xl">
              Khám phá & Sở hữu{" "}
              <span className="text-brand-300">bản nhạc</span> chất lượng cao
            </h1>
            <p className="mt-6 text-lg text-brand-200">
              Hàng trăm bản nhạc sheet music, audio từ các nhạc sĩ tài năng. Preview miễn phí, mua lẻ hoặc đăng ký Pro để stream toàn bộ catalog.
            </p>
            <div className="mt-8 flex flex-col sm:flex-row items-center justify-center gap-4">
              <Link href="/catalog" className="btn bg-white text-brand-800 hover:bg-brand-50 px-6 py-3 text-base font-semibold">
                Khám phá ngay <ArrowRight className="h-4 w-4" />
              </Link>
              <Link href="/subscription" className="btn border border-white/30 bg-white/10 text-white hover:bg-white/20 px-6 py-3 text-base font-semibold backdrop-blur">
                <Crown className="h-4 w-4 text-yellow-400" />
                Đăng ký Pro
              </Link>
            </div>
          </div>
        </div>
      </section>

      {/* Features */}
      <section className="py-20 bg-gray-50">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="text-center mb-12">
            <h2 className="text-3xl font-bold text-gray-900">Tất cả trong một nền tảng</h2>
            <p className="mt-3 text-gray-500">Preview, mua lẻ, hoặc stream không giới hạn với Pro</p>
          </div>
          <div className="grid grid-cols-1 gap-8 sm:grid-cols-3">
            <div className="card p-6 text-center">
              <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-brand-100">
                <Music className="h-6 w-6 text-brand-700" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900">Sheet Music PDF</h3>
              <p className="mt-2 text-sm text-gray-500">
                Preview trang đầu miễn phí. Mua để tải về PDF đầy đủ, sở hữu vĩnh viễn.
              </p>
            </div>
            <div className="card p-6 text-center">
              <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-green-100">
                <Headphones className="h-6 w-6 text-green-700" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900">Audio Streaming</h3>
              <p className="mt-2 text-sm text-gray-500">
                Nghe preview bất cứ lúc nào. Đăng ký Pro để stream toàn bộ catalog không giới hạn.
              </p>
            </div>
            <div className="card p-6 text-center">
              <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-yellow-100">
                <Crown className="h-6 w-6 text-yellow-700" />
              </div>
              <h3 className="text-lg font-semibold text-gray-900">Pro Subscription</h3>
              <p className="mt-2 text-sm text-gray-500">
                Truy cập không giới hạn toàn bộ audio catalog. Thanh toán theo tháng hoặc năm.
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* CTA */}
      <section className="py-20">
        <div className="mx-auto max-w-4xl px-4 sm:px-6 lg:px-8 text-center">
          <Star className="mx-auto h-10 w-10 text-yellow-400 mb-4" />
          <h2 className="text-3xl font-bold text-gray-900">Sẵn sàng khám phá?</h2>
          <p className="mt-3 text-gray-500 text-lg">
            Hàng chục bản nhạc đang chờ bạn khám phá. Preview miễn phí, không cần đăng ký.
          </p>
          <Link href="/catalog" className="btn-primary mt-8 px-8 py-3 text-base">
            Xem catalog ngay <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      </section>
    </div>
  );
}
