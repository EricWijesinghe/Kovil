import { SchedulePicker, type ScheduleValue } from "./SchedulePicker";
import { t } from "../../i18n/useT";

export interface SaveBarProps {
  changeCount: number;
  errorCount: number;
  busy: boolean;
  schedule: ScheduleValue;
  onScheduleChange: (next: ScheduleValue) => void;
  onReview: () => void;
  onDiscard: () => void;
}

/** Sticky save bar: count, schedule picker, discard, review. Review stays blocked on any error. */
export function SaveBar(props: SaveBarProps) {
  const { changeCount, errorCount, busy, schedule, onScheduleChange, onReview, onDiscard } = props;
  const blocked = changeCount === 0 || errorCount > 0 || schedule.error !== null || busy;
  return (
    <div role="region" aria-label={t("cc.save.region")} className="sticky bottom-0 flex flex-wrap items-center justify-between gap-3 rounded-2xl bg-white/90 p-3 shadow-[0_-1px_0_rgba(60,60,67,0.16)] backdrop-blur">
      <p className="text-sm text-[#515157]" aria-live="polite">{t("cc.save.count", { count: changeCount })}</p>
      <div className="flex flex-wrap items-center gap-3">
        <SchedulePicker onChange={onScheduleChange} />
        <button type="button" onClick={onDiscard} disabled={changeCount === 0 || busy} className="rounded-full px-4 py-2 text-[#1D1D1F] ring-1 ring-[rgba(60,60,67,0.16)] disabled:opacity-40">
          {t("cc.save.discard")}
        </button>
        <button type="button" onClick={onReview} disabled={blocked} className="rounded-full bg-[#FFB547] px-4 py-2 font-semibold text-[#1D1D1F] disabled:opacity-40">
          {schedule.applyAt ? t("cc.save.reviewSchedule") : t("cc.save.review")}
        </button>
      </div>
    </div>
  );
}
