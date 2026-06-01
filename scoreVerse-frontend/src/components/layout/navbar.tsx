"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { Music, ShoppingCart, Heart, LogOut, User, Menu, X, Crown } from "lucide-react";
import { useState } from "react";
import { useAuthStore } from "@/store/auth";
import { useCartStore } from "@/store/cart";
import { cn } from "@/lib/utils";

export function Navbar() {
  const pathname = usePathname();
  const router = useRouter();
  const { user, isAuthenticated, logout } = useAuthStore();
  const cart = useCartStore((s) => s.cart);
  const [mobileOpen, setMobileOpen] = useState(false);

  const cartCount = cart?.lines?.reduce((sum, l) => sum + l.quantity, 0) ?? 0;

  const handleLogout = async () => {
    await logout();
    router.push("/");
  };

  const navLinks = [
    { href: "/catalog", label: "Catalog" },
    { href: "/subscription", label: "Pro" },
  ];

  return (
    <header className="sticky top-0 z-50 border-b border-gray-200 bg-white/95 backdrop-blur-sm">
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex h-16 items-center justify-between">
          {/* Logo */}
          <Link href="/" className="flex items-center gap-2 font-bold text-brand-700">
            <Music className="h-6 w-6" />
            <span className="text-lg">ScoreVerse</span>
          </Link>

          {/* Desktop nav */}
          <nav className="hidden md:flex items-center gap-6">
            {navLinks.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                className={cn(
                  "text-sm font-medium transition-colors",
                  pathname.startsWith(link.href)
                    ? "text-brand-700"
                    : "text-gray-600 hover:text-gray-900"
                )}
              >
                {link.label === "Pro" ? (
                  <span className="flex items-center gap-1">
                    <Crown className="h-4 w-4 text-yellow-500" />
                    Pro
                  </span>
                ) : (
                  link.label
                )}
              </Link>
            ))}
          </nav>

          {/* Desktop actions */}
          <div className="hidden md:flex items-center gap-3">
            {isAuthenticated ? (
              <>
                <Link href="/wishlist" className="relative p-2 text-gray-600 hover:text-brand-700" title="Yêu thích">
                  <Heart className="h-5 w-5" />
                </Link>
                <Link href="/cart" className="relative p-2 text-gray-600 hover:text-brand-700" title="Giỏ hàng">
                  <ShoppingCart className="h-5 w-5" />
                  {cartCount > 0 && (
                    <span className="absolute -top-0.5 -right-0.5 flex h-4 w-4 items-center justify-center rounded-full bg-brand-600 text-[10px] font-bold text-white">
                      {cartCount > 9 ? "9+" : cartCount}
                    </span>
                  )}
                </Link>
                <div className="relative group">
                  <button className="flex items-center gap-2 rounded-full border border-gray-200 px-3 py-1.5 text-sm font-medium text-gray-700 hover:border-brand-300 hover:text-brand-700">
                    <User className="h-4 w-4" />
                    <span className="max-w-[120px] truncate">{user?.email.split("@")[0]}</span>
                  </button>
                  <div className="absolute right-0 top-full mt-1 hidden w-48 rounded-xl border border-gray-200 bg-white py-1 shadow-lg group-hover:block">
                    <Link href="/account/orders" className="flex items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50">
                      Lịch sử đơn hàng
                    </Link>
                    <Link href="/account/library" className="flex items-center gap-2 px-4 py-2 text-sm text-gray-700 hover:bg-gray-50">
                      Thư viện của tôi
                    </Link>
                    {user?.role === "ADMIN" && (
                      <Link href="/admin" className="flex items-center gap-2 px-4 py-2 text-sm text-brand-700 hover:bg-brand-50">
                        Quản trị
                      </Link>
                    )}
                    <hr className="my-1" />
                    <button
                      onClick={handleLogout}
                      className="flex w-full items-center gap-2 px-4 py-2 text-sm text-red-600 hover:bg-red-50"
                    >
                      <LogOut className="h-4 w-4" />
                      Đăng xuất
                    </button>
                  </div>
                </div>
              </>
            ) : (
              <>
                <Link href="/auth/login" className="btn-ghost text-sm">
                  Đăng nhập
                </Link>
                <Link href="/auth/register" className="btn-primary text-sm">
                  Đăng ký
                </Link>
              </>
            )}
          </div>

          {/* Mobile menu button */}
          <button
            className="md:hidden p-2 text-gray-600"
            onClick={() => setMobileOpen((o) => !o)}
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>

        {/* Mobile menu */}
        {mobileOpen && (
          <div className="md:hidden border-t border-gray-100 py-3 space-y-1">
            {navLinks.map((link) => (
              <Link
                key={link.href}
                href={link.href}
                onClick={() => setMobileOpen(false)}
                className="block px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 rounded-lg"
              >
                {link.label}
              </Link>
            ))}
            {isAuthenticated ? (
              <>
                <Link href="/cart" onClick={() => setMobileOpen(false)} className="block px-3 py-2 text-sm text-gray-700 hover:bg-gray-50 rounded-lg">
                  Giỏ hàng {cartCount > 0 && `(${cartCount})`}
                </Link>
                <Link href="/wishlist" onClick={() => setMobileOpen(false)} className="block px-3 py-2 text-sm text-gray-700 hover:bg-gray-50 rounded-lg">
                  Yêu thích
                </Link>
                <Link href="/account/orders" onClick={() => setMobileOpen(false)} className="block px-3 py-2 text-sm text-gray-700 hover:bg-gray-50 rounded-lg">
                  Đơn hàng
                </Link>
                <button onClick={handleLogout} className="block w-full text-left px-3 py-2 text-sm text-red-600 hover:bg-red-50 rounded-lg">
                  Đăng xuất
                </button>
              </>
            ) : (
              <div className="flex gap-2 px-3 pt-2">
                <Link href="/auth/login" onClick={() => setMobileOpen(false)} className="btn-outline flex-1">
                  Đăng nhập
                </Link>
                <Link href="/auth/register" onClick={() => setMobileOpen(false)} className="btn-primary flex-1">
                  Đăng ký
                </Link>
              </div>
            )}
          </div>
        )}
      </div>
    </header>
  );
}
