import type { ScheduleEntry } from "../api/types";
import { t } from "../../i18n/useT";

export interface ScheduleListProps {
  schedules: readonly ScheduleEntry[];
  busyId: string | null;
  onCancel: (id: string) => void;
}

/** Pending schedules only; cancel is always offered for a PENDING row (spec 1.7). */
export function ScheduleList({ schedules, busyId, onCancel }: ScheduleListProps) {
  const pending = schedules.filter((s) => s.status === "PENDING");
  if (pending.length === 0) return <p className="text-sm text-[#515157]">{t("cc.schedule.none")}</p>;
  return (
    <ul className="flex flex-col gap-2">
      {pending.map((s) => (
        <li key={s.id} className="flex items-center justify-between gap-3 rounded-2xl bg-[#F5F5F7] p-3">
          <div className="min-w-0">
            <p className="truncate font-mono text-sm text-[#1D1D1F]">{s.key}</p>
            <p className="text-xs text-[#6E6E73]">{t("cc.schedule.at", { at: s.applyAt })}</p>
          </div>
          <button type="button" disabled={busyId === s.id} onClick={() => onCancel(s.id)} aria-label={t("cc.schedule.cancelFor", { key: s.key })}
            className="rounded-full px-3 py-1 text-sm text-[#1D1D1F] ring-1 ring-[rgba(60,60,67,0.16)]">
            {t("cc.schedule.cancel")}
          </button>
        </li>
      ))}
    </ul>
  );
}
