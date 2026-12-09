import type { ReactNode } from "react";

/** Prototype `.pnl`: white 12px-radius card, 16px padding, optional header row (`.ph0`). */
export function Panel({ title, action, children, className = "" }: { readonly title?: ReactNode; readonly action?: ReactNode; readonly children: ReactNode; readonly className?: string }) {
  return (
    <section className={`mb-4 rounded-xl border border-rule bg-canvas p-4 ${className}`}>
      {(title !== undefined || action !== undefined) && (
        <div className="mb-3 flex items-center justify-between">
          {title !== undefined && <h2 className="text-[15px] font-bold">{title}</h2>}
          {action}
        </div>
      )}
      {children}
    </section>
  );
}
