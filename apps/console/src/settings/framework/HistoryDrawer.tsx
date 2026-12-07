import type { KeyboardEvent } from "react";
import type { HistoryEntry } from "../api/types";
import { t } from "../../i18n/useT";

export interface HistoryDrawerProps {
  settingKey: string;
  entries: readonly HistoryEntry[];
  currentVersion: number | undefined;
  canWrite: boolean;
  busy: boolean;
  onRollback: (version: number) => void;
  onClose: () => void;
}

const show = (v: unknown): string => (typeof v === "string" ? v : JSON.stringify(v) ?? "-");

/** Per-key version list. Rollback writes a new version equal to the chosen one; history is never rewritten. */
export function HistoryDrawer(props: HistoryDrawerProps) {
  const { settingKey, entries, currentVersion, canWrite, busy, onRollback, onClose } = props;
  const escape = (e: KeyboardEvent<HTMLElement>) => {
    if (e.key === "Escape") onClose();
  };
  return (
    <aside role="dialog" aria-modal="true" aria-labelledby="history-title" onKeyDown={escape} className="flex max-h-[80vh] w-full flex-col gap-3 overflow-y-auto rounded-3xl bg-white p-5 shadow-[0_8px_30px_rgba(0,0,0,0.12)]">
      <header className="flex items-center justify-between gap-2">
        <h2 id="history-title" className="font-mono text-base font-semibold text-[#1D1D1F]">{settingKey}</h2>
        <button type="button" onClick={onClose} className="rounded-full px-3 py-1 text-sm text-[#1D1D1F] ring-1 ring-[rgba(60,60,67,0.16)]">{t("cc.history.close")}</button>
      </header>
      {entries.length === 0 ? <p className="text-sm text-[#515157]">{t("cc.history.empty")}</p> : (
        <ol className="flex flex-col gap-2">
          {entries.map((entry) => (
            <li key={entry.version} className="rounded-2xl bg-[#F5F5F7] p-3">
              <p className="text-sm font-semibold text-[#1D1D1F]">
                {t("cc.history.version", { version: entry.version })}
                {entry.version === currentVersion && <span className="ml-2 text-xs text-[#515157]">{t("cc.history.current")}</span>}
              </p>
              <p className="text-xs text-[#6E6E73]">{t("cc.history.by", { actor: entry.actorRole, at: entry.createdAt })}</p>
              <p className="mt-1 text-sm text-[#515157]">{show(entry.old)} → <span className="text-[#1D1D1F]">{show(entry.new)}</span></p>
              {canWrite && entry.version !== currentVersion && (
                <button type="button" disabled={busy} onClick={() => onRollback(entry.version)} className="mt-2 rounded-full px-3 py-1 text-sm text-[#1D1D1F] ring-1 ring-[rgba(60,60,67,0.16)]">
                  {t("cc.history.rollback", { version: entry.version })}
                </button>
              )}
            </li>
          ))}
        </ol>
      )}
    </aside>
  );
}
