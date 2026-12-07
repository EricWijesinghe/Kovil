import { useState, type FormEvent, type KeyboardEvent } from "react";
import type { DiffEntry } from "../api/types";
import type { SettingSpec } from "../schema/types";
import { confirmSatisfied, confirmVerb, dangerousKeys } from "./danger";
import { t } from "../../i18n/useT";

export interface DiffPreviewProps {
  entries: readonly DiffEntry[];
  specOf: (key: string) => SettingSpec | undefined;
  busy: boolean;
  /** ISO time when the save is scheduled instead of applied now. */
  scheduledAt?: string | null;
  onConfirm: () => void;
  onCancel: () => void;
}

const show = (v: unknown): string => (typeof v === "string" ? v : v === undefined ? "-" : JSON.stringify(v));

/** Old/new per key with direction badge. Dangerous keys need their exact name typed before confirm enables. */
export function DiffPreview({ entries, specOf, busy, scheduledAt, onConfirm, onCancel }: DiffPreviewProps) {
  const [typed, setTyped] = useState<Record<string, string>>({});
  const danger = dangerousKeys(entries, specOf);
  const ready = !busy && confirmSatisfied(danger, typed);
  const first = entries.find((e) => e.key === danger[0]);
  const confirmLabel = danger.length === 1 && first
    ? `${t(confirmVerb(first.dangerDirection))} ${first.key}`
    : t("cc.diff.confirm");

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (ready) onConfirm();
  };
  const escape = (e: KeyboardEvent<HTMLDivElement>) => {
    if (e.key === "Escape" && !busy) onCancel();
  };

  return (
    <div role="dialog" aria-modal="true" aria-labelledby="diff-title" onKeyDown={escape} className="rounded-3xl bg-white p-5 shadow-[0_8px_30px_rgba(0,0,0,0.12)]">
      <h2 id="diff-title" className="text-lg font-semibold text-[#1D1D1F]">{t("cc.diff.title")}</h2>
      <form onSubmit={submit} className="mt-3 flex flex-col gap-3">
        <ul className="flex flex-col gap-2">
          {entries.map((entry) => (
            <DiffRow key={entry.key} entry={entry} dangerous={danger.includes(entry.key)} />
          ))}
        </ul>
        {danger.map((key, i) => (
          <label key={key} className="flex flex-col gap-1 text-sm text-[#515157]">
            {t("cc.diff.typeKey", { key })}
            <input type="text" autoComplete="off" spellCheck={false} autoFocus={i === 0} value={typed[key] ?? ""}
              onChange={(e) => setTyped({ ...typed, [key]: e.target.value })}
              className="rounded-xl border border-[rgba(60,60,67,0.16)] px-3 py-2 font-mono text-[#1D1D1F]" />
          </label>
        ))}
        {scheduledAt && <p className="text-sm text-[#515157]">{t("cc.diff.scheduledAt", { at: scheduledAt })}</p>}
        <div className="flex justify-end gap-2">
          <button type="button" onClick={onCancel} className="rounded-full px-4 py-2 text-[#1D1D1F] ring-1 ring-[rgba(60,60,67,0.16)]">
            {t("cc.diff.cancel")}
          </button>
          <button type="submit" disabled={!ready} className="rounded-full bg-[#FFB547] px-4 py-2 font-semibold text-[#1D1D1F] disabled:opacity-40">
            {confirmLabel}
          </button>
        </div>
      </form>
    </div>
  );
}

function DiffRow({ entry, dangerous }: { entry: DiffEntry; dangerous: boolean }) {
  return (
    <li className="rounded-2xl bg-[#F5F5F7] p-3">
      <div className="flex flex-wrap items-center gap-2">
        <span className="font-mono text-sm text-[#1D1D1F]">{entry.key}</span>
        {entry.dangerDirection !== "NONE" && (
          <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${dangerous ? "bg-[#FDECEA] text-[#C0152F]" : "text-[#515157]"}`}>
            {t(entry.dangerDirection === "UP" ? "cc.badge.dangerUp" : "cc.badge.dangerDown")}
          </span>
        )}
        {entry.critical && <span className="rounded-full px-2 py-0.5 text-xs text-[#515157] ring-1 ring-[rgba(60,60,67,0.16)]">{t("cc.badge.critical")}</span>}
      </div>
      <p className="mt-1 text-sm text-[#515157]">{show(entry.old)} → <span className="text-[#1D1D1F]">{show(entry.new)}</span></p>
    </li>
  );
}
