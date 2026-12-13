import { useState } from "react";
import { t } from "../i18n/useT";
import { isSelectable, monthCells, monthOf, shiftMonth } from "./calendarRules";

/**
 * Prototype `.calpick .cal`: one month, Monday first, days before `min` disabled, the picked day black.
 * Used for fee increase dates (적용일 선택), which must be at least 30 days out.
 */
export function MonthCalendar({ value, min, onChange, label }: { value: string; min: string; onChange: (day: string) => void; label: string }) {
  const [shown, setShown] = useState(() => monthOf(value || min));
  const cells = monthCells(shown.year, shown.month);
  return (
    <div role="group" aria-label={label} className="w-64 rounded-xl border border-hairline bg-white p-3 text-sm">
      <div className="mb-2 flex items-center justify-between">
        <button type="button" aria-label={t("cal.prev")} className="px-2 text-dim" onClick={() => setShown(shiftMonth(shown, -1))}>‹</button>
        <b>{t("cal.month", { year: shown.year, month: shown.month + 1 })}</b>
        <button type="button" aria-label={t("cal.next")} className="px-2 text-dim" onClick={() => setShown(shiftMonth(shown, 1))}>›</button>
      </div>
      <div className="grid grid-cols-7 gap-1 text-center tabular-nums">
        {cells.map((day, i) =>
          day === null ? (
            <span key={`pad-${i}`} />
          ) : (
            <button
              key={day}
              type="button"
              disabled={!isSelectable(day, min)}
              aria-pressed={day === value}
              onClick={() => onChange(day)}
              className={`h-8 rounded-md ${day === value ? "bg-ink font-bold text-white" : "hover:bg-black/[0.05]"} disabled:text-[#cccccc] disabled:hover:bg-transparent`}
            >
              {Number(day.slice(8))}
            </button>
          ),
        )}
      </div>
      <small className="mt-2 block text-xs text-dim">{t("fees.calendarHint", { date: min })}</small>
    </div>
  );
}
