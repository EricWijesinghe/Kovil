import type { InputHTMLAttributes, ReactNode } from "react";

/** Prototype `.pf`: 13px semibold label above a 40px input. `error` draws the red border and message. */
export function Field({ label, error, hint, children }: { readonly label: ReactNode; readonly error?: string | undefined; readonly hint?: string | undefined; readonly children: ReactNode }) {
  return (
    <label className="mb-3 block">
      <span className="mb-1.5 block text-[13px] font-semibold">{label}</span>
      {children}
      {error !== undefined && <small className="mt-1 block text-xs text-[#D92D20]">{error}</small>}
      {error === undefined && hint !== undefined && <small className="mt-1 block text-xs text-[#888888]">{hint}</small>}
    </label>
  );
}

export function TextInput({ invalid = false, className = "", ...rest }: InputHTMLAttributes<HTMLInputElement> & { readonly invalid?: boolean }) {
  return (
    <input
      className={`h-10 w-full rounded-[10px] border bg-canvas px-3 text-sm ${invalid ? "border-[1.5px] border-[#F04438]" : "border-[#dddddd]"} ${className}`}
      {...rest}
    />
  );
}
