import { cn } from "@/lib/utils";

export function Spinner({ className }: { className?: string }) {
  return (
    <div
      className={cn(
        "animate-spin rounded-full border-2 border-gray-200 border-t-brand-600",
        className ?? "h-5 w-5"
      )}
    />
  );
}

export function PageSpinner() {
  return (
    <div className="flex min-h-[300px] items-center justify-center">
      <Spinner className="h-8 w-8" />
    </div>
  );
}
