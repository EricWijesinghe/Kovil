import { useEffect, useId, useRef, type KeyboardEvent, type ReactNode } from "react";
import { t } from "../i18n/useT";
import { Button, Panel } from "./primitives";
import { FOCUSABLE, nextTrapIndex } from "./ReasonModal";

export interface ConfirmDialogProps {
  title: string;
  children: ReactNode;
  confirmLabel: string;
  busy?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

/** Confirm without a reason: focus trapped, Escape cancels, focus returns to the opener. */
export function ConfirmDialog({ title, children, confirmLabel, busy = false, onConfirm, onCancel }: ConfirmDialogProps) {
  const dialogRef = useRef<HTMLDivElement>(null);
  const titleId = useId();

  useEffect(() => {
    const opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    const buttons = dialogRef.current?.querySelectorAll<HTMLElement>("button");
    buttons?.item(buttons.length - 1).focus();
    return () => opener?.focus();
  }, []);

  const trap = (e: KeyboardEvent<HTMLDivElement>) => {
    if (e.key === "Escape") return onCancel();
    if (e.key !== "Tab" || !dialogRef.current) return;
    const items = [...dialogRef.current.querySelectorAll<HTMLElement>(FOCUSABLE)];
    const next = nextTrapIndex(items.indexOf(document.activeElement as HTMLElement), items.length, e.shiftKey);
    if (next >= 0) {
      e.preventDefault();
      items[next]?.focus();
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4 fade-in motion-reduce:animate-none">
      <div ref={dialogRef} role="dialog" aria-modal="true" aria-labelledby={titleId} onKeyDown={trap} className="pop-in motion-reduce:animate-none w-full max-w-lg">
        <Panel strong className="flex flex-col gap-4">
          <h2 id={titleId} className="text-lg font-semibold">{title}</h2>
          {children}
          <div className="flex justify-end gap-2">
            <Button variant="ghost" onClick={onCancel}>{t("rm.cancel")}</Button>
            <Button variant="trust" disabled={busy} onClick={onConfirm}>{confirmLabel}</Button>
          </div>
        </Panel>
      </div>
    </div>
  );
}
