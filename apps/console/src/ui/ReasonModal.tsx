import { useEffect, useId, useRef, useState, type KeyboardEvent, type ReactNode } from "react";
import { createPortal } from "react-dom";
import { t } from "../i18n/useT";
import { Button, Muted, Panel, TextArea } from "./primitives";

export const FOCUSABLE = 'button:not([disabled]), textarea:not([disabled]), input:not([disabled]), [href], [tabindex]:not([tabindex="-1"])';

/** A dangerous action needs a non-blank reason before it can be confirmed (issue 378). */
export const canConfirmReason = (reason: string): boolean => reason.trim().length > 0;

/** Index to focus after Tab (or Shift+Tab) inside a trap of `count` items; wraps at both ends. */
export const nextTrapIndex = (current: number, count: number, backwards: boolean): number => {
  if (count <= 0) return -1;
  if (backwards) return current <= 0 ? count - 1 : current - 1;
  return current >= count - 1 ? 0 : current + 1;
};

/** A one-tap reason that fills the textarea; the admin can still edit it before confirming. */
export interface ReasonPreset {
  label: string;
  text: string;
}

export interface ReasonModalProps {
  title: string;
  body?: string;
  /** Optional facts shown above the body, e.g. a key-value list. */
  details?: ReactNode;
  confirmLabel: string;
  /** Red title for destructive actions (prototype danger modal). */
  danger?: boolean;
  /** Extra read-only rows above the reason field, e.g. the amount being reclaimed. */
  summary?: ReactNode;
  presets?: readonly ReasonPreset[];
  /** Destructive actions stay red; a neutral confirm (e.g. PII view) is black like the prototype `k` button. */
  confirmVariant?: "danger" | "primary";
  onConfirm: (reason: string) => void;
  onCancel: () => void;
}

/**
 * Shared confirm dialog for dangerous admin actions. Confirm stays disabled until a reason is typed.
 * Focus is trapped inside the dialog, Escape cancels, and focus returns to the opener on close.
 */
export function ReasonModal({ title, body, details, confirmLabel, danger = false, summary, presets = [], confirmVariant = "danger", onConfirm, onCancel }: ReasonModalProps) {
  const [reason, setReason] = useState("");
  const [selected, setSelected] = useState<string | null>(null);
  const dialogRef = useRef<HTMLFormElement>(null);
  const titleId = useId();
  const ready = canConfirmReason(reason);

  useEffect(() => {
    const opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    dialogRef.current?.querySelector<HTMLElement>("textarea")?.focus();
    return () => opener?.focus();
  }, []);

  const trap = (e: KeyboardEvent<HTMLFormElement>) => {
    if (e.key === "Escape") return onCancel();
    if (e.key !== "Tab" || !dialogRef.current) return;
    const items = [...dialogRef.current.querySelectorAll<HTMLElement>(FOCUSABLE)];
    const index = items.indexOf(document.activeElement as HTMLElement);
    const next = nextTrapIndex(index, items.length, e.shiftKey);
    if (next >= 0) {
      e.preventDefault();
      items[next]?.focus();
    }
  };

  const submit = (e: { preventDefault: () => void }) => {
    e.preventDefault();
    if (ready) onConfirm(reason.trim());
  };

  // Portal to body: the route wrapper carries a transform, which would otherwise clip the fixed overlay.
  return createPortal(
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4  fade-in motion-reduce:animate-none">
      <form
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        onSubmit={submit}
        onKeyDown={trap}
        className="pop-in motion-reduce:animate-none w-full max-w-sm"
      >
        <Panel strong className="flex flex-col gap-3 rounded-[14px]">
          <h2 id={titleId} className={`text-lg font-semibold ${danger ? "text-danger" : ""}`}>{title}</h2>
          {details}
          {body ? <Muted>{body}</Muted> : null}
          {summary}
          {presets.length > 0 ? (
            <div role="radiogroup" aria-label={title} className="flex flex-col">
              {presets.map((p) => (
                <label key={p.label} className="flex cursor-pointer items-center gap-3 border-b border-hairline py-3 text-sm last:border-b-0">
                  <input
                    type="radio"
                    name={`${titleId}-preset`}
                    checked={selected === p.label}
                    onChange={() => {
                      setSelected(p.label);
                      setReason(p.text);
                    }}
                    className="h-4 w-4 accent-black"
                  />
                  {p.label}
                </label>
              ))}
            </div>
          ) : null}
          <TextArea
            label={t("rm.reasonLabel")}
            required
            aria-required="true"
            rows={3}
            value={reason}
            onChange={(e) => setReason(e.target.value)}
          />
          {reason.length > 0 && !ready ? <p role="alert" className="text-sm text-danger">{t("rm.reasonRequired")}</p> : null}
          <div className="flex justify-end gap-2">
            <Button variant="ghost" onClick={onCancel}>{t("rm.cancel")}</Button>
            <Button variant={confirmVariant} type="submit" disabled={!ready}>{confirmLabel}</Button>
          </div>
        </Panel>
      </form>
    </div>,
    document.body,
  );
}
