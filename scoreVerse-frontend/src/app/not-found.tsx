import Link from "next/link";
import { Music } from "lucide-react";

export default function NotFound() {
  return (
    <div className="flex min-h-[500px] flex-col items-center justify-center text-center px-4">
      <Music className="h-16 w-16 text-gray-200 mb-4" />
      <h1 className="text-4xl font-bold text-gray-900 mb-2">404</h1>
      <p className="text-gray-500 mb-8">Trang bạn tìm kiếm không tồn tại.</p>
      <Link href="/" className="btn-primary">Về trang chủ</Link>
    </div>
  );
}
