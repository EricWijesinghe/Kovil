import { useState } from "react";
import { localToIso, validateApplyAt, type ScheduleError } from "./schedule";
import { t } from "../../i18n/useT";

/** `applyAt` is null for "apply now". `error` blocks the save bar while set. */
export interface ScheduleValue {
  applyAt: string | null;
  error: ScheduleError | null;
}

export function SchedulePicker({ onChange }: { onChange: (next: ScheduleValue) => void }) {
  const [local, setLocal] = useState("");
  const update = (text: string) => {
    setLocal(text);
    const applyAt = localToIso(text);
    const error = applyAt ? validateApplyAt(applyAt, Date.now()) : null;
    onChange({ applyAt: error ? null : applyAt, error: applyAt === null && text ? "cc.err.schedule.invalid" : error });
  };
  return (
    <label className="flex items-center gap-2 text-sm text-[#515157]">
      {t("cc.schedule.applyAt")}
      <input type="datetime-local" value={local} onChange={(e) => update(e.target.value)}
        className="rounded-xl border border-[rgba(60,60,67,0.16)] bg-white px-2 py-1 text-[#1D1D1F]" />
      {local && (
        <button type="button" onClick={() => update("")} className="text-[#1D1D1F] underline">{t("cc.schedule.clear")}</button>
      )}
    </label>
  );
}
