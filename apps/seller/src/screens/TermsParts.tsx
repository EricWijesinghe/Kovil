import { useState } from "react";
import type { LegalDocument } from "../termsRules";
import { Button } from "../ui/Button";

interface TermsRowProps {
  readonly label: string;
  readonly checked: boolean;
  readonly viewLabel: string;
  readonly onToggle: () => void;
  /** Published text for this row; null keeps the 보기 link disabled. */
  readonly document: LegalDocument | null;
}

/** Prototype `.pckr`: checkbox, label, and a 보기 link that expands the published text below the row. */
export function TermsRow({ label, checked, viewLabel, onToggle, document }: TermsRowProps) {
  const [open, setOpen] = useState(false);
  return (
    <div className="border-b border-[#f4f4f5] py-2.5 text-sm last:border-b-0">
      <div className="flex items-center gap-2.5">
        <label className="flex flex-1 cursor-pointer items-start gap-2.5">
          <input type="checkbox" className="mt-0.5 size-4 accent-ink" checked={checked} onChange={onToggle} />
          <span className="flex-1 leading-snug">{label}</span>
        </label>
        <button
          type="button"
          disabled={document === null}
          aria-expanded={open}
          onClick={() => setOpen((v) => !v)}
          className="text-xs text-[#888] underline disabled:cursor-not-allowed disabled:no-underline disabled:opacity-60"
        >
          {viewLabel}
        </button>
      </div>
      {open && document !== null && (
        <section aria-label={document.title} className="mt-2 max-h-60 overflow-y-auto rounded-[10px] border border-[#eeeeee] bg-white p-3">
          <h2 className="m-0 mb-1.5 text-[13px] font-bold">{document.title}</h2>
          <p className="m-0 whitespace-pre-wrap text-xs leading-5 text-[#444444]">{document.body}</p>
        </section>
      )}
    </div>
  );
}

interface TermsStatusProps {
  readonly message: string;
  readonly action?: { readonly label: string; readonly onClick: () => void };
}

/** Full-page status for loading, load failure, and already-accepted states. */
export function TermsStatus({ message, action }: TermsStatusProps) {
  return (
    <div className="flex min-h-screen items-center justify-center bg-white p-8">
      <div className="flex w-[360px] flex-col items-center gap-4 text-center">
        <p className="m-0 text-sm text-dim">{message}</p>
        {action !== undefined && (
          <Button variant="outline" size="md" onClick={action.onClick}>
            {action.label}
          </Button>
        )}
      </div>
    </div>
  );
}
