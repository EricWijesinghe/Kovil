import { SchedulePicker, type ScheduleValue } from "./SchedulePicker";
import { t } from "../../i18n/useT";
import { Button } from "../../ui/primitives";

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
    <div role="region" aria-label={t("cc.save.region")} className="sticky bottom-0 flex flex-wrap items-center justify-between gap-3 border-t border-hairline bg-white py-3">
      <p className="text-sm text-dim" aria-live="polite">{t("cc.save.count", { count: changeCount })}</p>
      <div className="flex flex-wrap items-center gap-3">
        <SchedulePicker onChange={onScheduleChange} />
        <Button variant="ghost" onClick={onDiscard} disabled={changeCount === 0 || busy}>
          {t("cc.save.discard")}
        </Button>
        <Button onClick={onReview} disabled={blocked}>
          {schedule.applyAt ? t("cc.save.reviewSchedule") : t("cc.save.review")}
        </Button>
      </div>
    </div>
  );
}
