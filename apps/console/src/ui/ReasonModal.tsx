import { useEffect, useId, useRef, useState, type KeyboardEvent } from "react";
import { t } from "../i18n/useT";
import { Button, Muted, Panel, TextArea } from "./primitives";

const FOCUSABLE = 'button:not([disabled]), textarea:not([disabled]), input:not([disabled]), [href], [tabindex]:not([tabindex="-1"])';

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
  body: string;
  confirmLabel: string;
  presets?: readonly ReasonPreset[];
  onConfirm: (reason: string) => void;
  onCancel: () => void;
}

/**
 * Shared confirm dialog for dangerous admin actions. Confirm stays disabled until a reason is typed.
 * Focus is trapped inside the dialog, Escape cancels, and focus returns to the opener on close.
 */
export function ReasonModal({ title, body, confirmLabel, presets = [], onConfirm, onCancel }: ReasonModalProps) {
  const [reason, setReason] = useState("");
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

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4 backdrop-blur-sm fade-in motion-reduce:animate-none">
      <form
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        onSubmit={submit}
        onKeyDown={trap}
        className="pop-in motion-reduce:animate-none w-full max-w-sm"
      >
        <Panel strong className="flex flex-col gap-3">
          <h2 id={titleId} className="text-lg font-semibold">{title}</h2>
          <Muted>{body}</Muted>
          {presets.length > 0 ? (
            <div className="flex flex-wrap gap-2">
              {presets.map((p) => (
                <Button key={p.label} type="button" variant="ghost" onClick={() => setReason(p.text)}>{p.label}</Button>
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
            <Button variant="danger" type="submit" disabled={!ready}>{confirmLabel}</Button>
          </div>
        </Panel>
      </form>
    </div>
  );
}
