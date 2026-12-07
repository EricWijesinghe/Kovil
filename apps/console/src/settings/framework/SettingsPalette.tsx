import { useEffect, useMemo, useState, type KeyboardEvent } from "react";
import type { Capabilities, SettingSpec } from "../schema/types";
import { searchSettings, type SettingCopy } from "./search";
import { t } from "../../i18n/useT";

export interface SettingsPaletteProps {
  open: boolean;
  specs: readonly SettingSpec[];
  caps: Capabilities;
  copyOf: (key: string) => SettingCopy;
  onOpenKey: (key: string) => void;
  onClose: () => void;
}

/** Ctrl+K / Cmd+K toggles the palette. Registered once by the console shell. */
export function useCtrlK(toggle: () => void): void {
  useEffect(() => {
    const onKey = (e: globalThis.KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        toggle();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [toggle]);
}

/** Settings palette: arrow keys move, Enter opens the field, Escape closes. Results honour caller capabilities. */
export function SettingsPalette({ open, specs, caps, copyOf, onOpenKey, onClose }: SettingsPaletteProps) {
  const [query, setQuery] = useState("");
  const [active, setActive] = useState(0);
  const hits = useMemo(() => searchSettings(specs, caps, copyOf, query), [specs, caps, copyOf, query]);
  if (!open) return null;

  const choose = (index: number) => {
    const hit = hits[index];
    if (hit) {
      onOpenKey(hit.key);
      onClose();
    }
  };
  const onKey = (e: KeyboardEvent<HTMLDivElement>) => {
    if (e.key === "Escape") onClose();
    if (e.key === "ArrowDown") setActive((i) => Math.min(i + 1, hits.length - 1));
    if (e.key === "ArrowUp") setActive((i) => Math.max(i - 1, 0));
    if (e.key === "Enter") choose(active);
  };

  return (
    <div role="dialog" aria-modal="true" aria-label={t("cc.palette.label")} onKeyDown={onKey} className="w-full max-w-xl rounded-3xl bg-white p-4 shadow-[0_8px_30px_rgba(0,0,0,0.12)]">
      <input type="search" role="combobox" aria-expanded="true" aria-controls="settings-palette-list" aria-autocomplete="list"
        aria-activedescendant={hits[active] ? `palette-${hits[active].key}` : undefined} autoFocus value={query}
        placeholder={t("cc.palette.placeholder")} onChange={(e) => { setQuery(e.target.value); setActive(0); }}
        className="w-full rounded-xl border border-[rgba(60,60,67,0.16)] px-3 py-2 text-[#1D1D1F]" />
      <ul id="settings-palette-list" role="listbox" className="mt-2 flex max-h-80 flex-col gap-1 overflow-y-auto">
        {hits.map((hit, i) => (
          <li key={hit.key} id={`palette-${hit.key}`} role="option" aria-selected={i === active} onMouseEnter={() => setActive(i)} onClick={() => choose(i)}
            className={`cursor-pointer rounded-xl px-3 py-2 ${i === active ? "bg-[#F5F5F7]" : ""}`}>
            <p className="text-sm text-[#1D1D1F]">{hit.label}</p>
            <p className="font-mono text-xs text-[#6E6E73]">{hit.key} · {hit.group}</p>
          </li>
        ))}
      </ul>
    </div>
  );
}
