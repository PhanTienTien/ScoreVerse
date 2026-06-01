"use client";

import { useState } from "react";
import { ChevronLeft, ChevronRight, ZoomIn, ZoomOut, Lock } from "lucide-react";
import { mediaUrl } from "@/lib/api-client";
import { cn } from "@/lib/utils";
import type { MediaAsset } from "@/lib/types";

interface PdfPreviewViewerProps {
  pages: MediaAsset[];
}

export function PdfPreviewViewer({ pages }: PdfPreviewViewerProps) {
  const [currentPage, setCurrentPage] = useState(0);
  const [zoom, setZoom] = useState(100);

  if (pages.length === 0) return null;

  const page = pages[currentPage];
  const isBlurred = currentPage > 0;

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
      <div className="relative overflow-hidden rounded-lg border border-gray-200 bg-gray-50">
        {(page.publicUrl || page.id) && (
          <div className="relative" style={{ width: `${zoom}%`, margin: "0 auto" }}>
            <img
              src={page.publicUrl ?? mediaUrl.preview(page.id)}
              alt={`Trang ${currentPage + 1}`}
              className={cn(
                "w-full h-auto",
                isBlurred && "blur-sm brightness-90"
              )}
            />
            {isBlurred && (
              <div className="absolute inset-0 flex flex-col items-center justify-center gap-2">
                <div className="bg-black/50 rounded-2xl px-5 py-4 flex flex-col items-center gap-2 backdrop-blur-sm">
                  <Lock className="h-7 w-7 text-white" />
                  <p className="text-sm font-semibold text-white">Mua để xem đầy đủ</p>
                  <p className="text-xs text-white/70">Trang {currentPage + 1} trở đi cần mua bản nhạc</p>
                </div>
              </div>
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
