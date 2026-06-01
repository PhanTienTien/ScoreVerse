"use client";

import { useState } from "react";
import { ChevronLeft, ChevronRight, ZoomIn, ZoomOut, Lock } from "lucide-react";
import { mediaUrl } from "@/lib/api-client";
import type { MediaAsset } from "@/lib/types";

interface PdfPreviewViewerProps {
  pages: MediaAsset[];
}

export function PdfPreviewViewer({ pages }: PdfPreviewViewerProps) {
  const [currentPage, setCurrentPage] = useState(0);
  const [zoom, setZoom] = useState(100);

  if (pages.length === 0) return null;

  const page = pages[currentPage];
  const isLocked = currentPage > 0;

  return (
    <div className="flex flex-col gap-3">
      {/* Page counter */}
      <div className="flex items-center justify-between text-sm text-gray-500">
        <span>Trang {currentPage + 1} / {pages.length}</span>
        <div className="flex items-center gap-2">
          <button onClick={() => setZoom(z => Math.max(50, z - 25))} className="p-1 hover:text-gray-800 disabled:opacity-40" disabled={zoom <= 50}>
            <ZoomOut className="h-4 w-4" />
          </button>
          <span className="text-xs">{zoom}%</span>
          <button onClick={() => setZoom(z => Math.min(200, z + 25))} className="p-1 hover:text-gray-800 disabled:opacity-40" disabled={zoom >= 200}>
            <ZoomIn className="h-4 w-4" />
          </button>
        </div>
      </div>

      {/* Page image */}
      <div className="overflow-hidden rounded-lg border border-gray-200 bg-gray-50">
        {(page.publicUrl || page.id) && (
          <div style={{ width: `${zoom}%`, margin: "0 auto" }}>
            {!isLocked ? (
              /* Trang 1: hiển thị toàn bộ, sắc nét */
              <img
                src={page.publicUrl ?? mediaUrl.preview(page.id)}
                alt="Trang 1"
                className="w-full h-auto block"
              />
            ) : (
              /* Trang 2+: clip chỉ hiện 2/5 trên, không overlay lên vùng hiển thị
                 A4 ratio ≈ 1.414 → 0.40 × 1.414 × 100% ≈ 56.6% */
              <>
                <div className="relative overflow-hidden" style={{ paddingBottom: "56.6%" }}>
                  <img
                    src={page.publicUrl ?? mediaUrl.preview(page.id)}
                    alt={`Trang ${currentPage + 1}`}
                    className="absolute inset-x-0 top-0 w-full h-auto"
                  />
                </div>
                <div className="flex items-center justify-center gap-1.5 py-2 border-t border-gray-200 bg-gray-50 text-gray-500">
                  <Lock className="h-3.5 w-3.5" />
                  <span className="text-xs font-medium">Mua để xem đầy đủ</span>
                </div>
              </>
            )}
          </div>
        )}
      </div>

      {/* Navigation */}
      {pages.length > 1 && (
        <div className="flex items-center justify-center gap-3">
          <button
            onClick={() => setCurrentPage(p => Math.max(0, p - 1))}
            disabled={currentPage === 0}
            className="btn-outline px-3 py-1.5 text-sm disabled:opacity-40"
          >
            <ChevronLeft className="h-4 w-4" />
          </button>
          <div className="flex gap-1">
            {pages.map((_, i) => (
              <button key={i}
                onClick={() => setCurrentPage(i)}
                className={`h-2 w-2 rounded-full transition-all ${i === currentPage ? "bg-brand-600 w-4" : "bg-gray-300 hover:bg-gray-400"}`}
              />
            ))}
          </div>
          <button
            onClick={() => setCurrentPage(p => Math.min(pages.length - 1, p + 1))}
            disabled={currentPage >= pages.length - 1}
            className="btn-outline px-3 py-1.5 text-sm disabled:opacity-40"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>
      )}
    </div>
  );
}
