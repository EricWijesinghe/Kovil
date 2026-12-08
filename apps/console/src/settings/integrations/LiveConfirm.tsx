import { useEffect, useId, useRef, useState, type FormEvent, type KeyboardEvent } from "react";
import { t } from "../../i18n/useT";
import { nextTrapIndex } from "../../ui/ReasonModal";
import { LIVE_WORD, isLiveConfirmed } from "./integrations";
import { GHOST_BTN, INPUT, PRIMARY_BTN } from "./styles";

const FOCUSABLE = 'button:not([disabled]), input:not([disabled])';

/** Typed confirmation before switching a vendor to live mode. Confirm stays disabled until LIVE is typed. */
export function LiveConfirm({ vendorLabel, onConfirm, onCancel }: { vendorLabel: string; onConfirm: () => void; onCancel: () => void }) {
  const [typed, setTyped] = useState("");
  const ref = useRef<HTMLFormElement>(null);
  const titleId = useId();
  const inputId = useId();
  const ready = isLiveConfirmed(typed);

  useEffect(() => {
    const opener = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    ref.current?.querySelector<HTMLInputElement>("input")?.focus();
    return () => opener?.focus();
  }, []);

  const trap = (e: KeyboardEvent<HTMLFormElement>) => {
    if (e.key === "Escape") return onCancel();
    if (e.key !== "Tab" || !ref.current) return;
    const items = [...ref.current.querySelectorAll<HTMLElement>(FOCUSABLE)];
    const next = nextTrapIndex(items.indexOf(document.activeElement as HTMLElement), items.length, e.shiftKey);
    if (next >= 0) {
      e.preventDefault();
      items[next]?.focus();
    }
  };

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (ready) onConfirm();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30 p-4">
      <form ref={ref} role="dialog" aria-modal="true" aria-labelledby={titleId} onSubmit={submit} onKeyDown={trap}
        className="flex w-full max-w-sm flex-col gap-3 rounded-2xl bg-white p-5 shadow-lg">
        <h2 id={titleId} className="text-lg font-semibold">{t("cc.integrations.live.title", { vendor: vendorLabel })}</h2>
        <p className="text-sm text-dim">{t("cc.integrations.live.body")}</p>
        <label htmlFor={inputId} className="text-sm font-medium">{t("cc.integrations.live.typeWord", { word: LIVE_WORD })}</label>
        <input id={inputId} type="text" autoComplete="off" spellCheck={false} value={typed} className={INPUT} onChange={(e) => setTyped(e.target.value)} />
        <div className="flex justify-end gap-2">
          <button type="button" className={GHOST_BTN} onClick={onCancel}>{t("cc.integrations.cancel")}</button>
          <button type="submit" className={PRIMARY_BTN} disabled={!ready}>{t("cc.integrations.live.confirm")}</button>
        </div>
      </form>
    </div>
  );
}
