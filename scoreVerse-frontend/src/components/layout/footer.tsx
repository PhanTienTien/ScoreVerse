import Link from "next/link";
import { Music } from "lucide-react";

export function Footer() {
  return (
    <footer className="border-t border-gray-200 bg-gray-50">
      <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
        <div className="grid grid-cols-2 gap-8 md:grid-cols-4">
          <div className="col-span-2 md:col-span-1">
            <Link href="/" className="flex items-center gap-2 font-bold text-brand-700">
              <Music className="h-5 w-5" />
              <span>ScoreVerse</span>
            </Link>
            <p className="mt-2 text-sm text-gray-500">
              Kho nhạc bản số chất lượng cao cho người yêu âm nhạc Việt Nam.
            </p>
          </div>
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-gray-400">Khám phá</h3>
            <ul className="mt-3 space-y-2">
              <li><Link href="/catalog" className="text-sm text-gray-600 hover:text-brand-700">Catalog</Link></li>
              <li><Link href="/subscription" className="text-sm text-gray-600 hover:text-brand-700">Pro Subscription</Link></li>
            </ul>
          </div>
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-gray-400">Tài khoản</h3>
            <ul className="mt-3 space-y-2">
              <li><Link href="/account/orders" className="text-sm text-gray-600 hover:text-brand-700">Đơn hàng</Link></li>
              <li><Link href="/account/library" className="text-sm text-gray-600 hover:text-brand-700">Thư viện</Link></li>
              <li><Link href="/wishlist" className="text-sm text-gray-600 hover:text-brand-700">Yêu thích</Link></li>
            </ul>
          </div>
          <div>
            <h3 className="text-xs font-semibold uppercase tracking-wider text-gray-400">Công ty</h3>
            <ul className="mt-3 space-y-2">
              <li><Link href="/about" className="text-sm text-gray-600 hover:text-brand-700">Về chúng tôi</Link></li>
              <li><Link href="/contact" className="text-sm text-gray-600 hover:text-brand-700">Liên hệ</Link></li>
            </ul>
          </div>
        </div>
        <div className="mt-8 border-t border-gray-200 pt-6 text-center text-xs text-gray-400">
          © {new Date().getFullYear()} ScoreVerse. All rights reserved.
        </div>
      </div>
    </footer>
  );
}
