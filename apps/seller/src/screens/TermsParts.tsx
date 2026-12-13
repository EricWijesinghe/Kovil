import { Button } from "../ui/Button";

interface TermsRowProps {
  readonly label: string;
  readonly checked: boolean;
  readonly viewLabel: string;
  readonly onToggle: () => void;
}

/** Prototype `.pckr`: checkbox, label, and a 보기 link. The link stays disabled until the terms text endpoint exists. */
export function TermsRow({ label, checked, viewLabel, onToggle }: TermsRowProps) {
  return (
    <div className="flex items-center gap-2.5 border-b border-[#f4f4f5] py-2.5 text-sm last:border-b-0">
      <label className="flex flex-1 cursor-pointer items-start gap-2.5">
        <input type="checkbox" className="mt-0.5 size-4 accent-ink" checked={checked} onChange={onToggle} />
        <span className="flex-1 leading-snug">{label}</span>
      </label>
      <button type="button" disabled className="text-xs text-[#888] underline disabled:cursor-not-allowed disabled:no-underline disabled:opacity-60">
        {viewLabel}
      </button>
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
