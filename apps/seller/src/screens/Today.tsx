import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { Panel } from "../ui/Panel";
import { PageFrame } from "../ui/PageFrame";
import { useDashboardSummary } from "../useDashboardSummary";
import { kpiCards, type KpiTone } from "../todayRules";

export function TodayScreen() {
  const { t, locale } = useT();
  const summary = useDashboardSummary();
  const today = new Date().toLocaleDateString(locale === "ko" ? "ko-KR" : "en-US", {
    month: "long",
    day: "numeric",
    weekday: "short",
  });

  return (
    <PageFrame title={t("today.title")}>
      <p className="mb-3.5 text-[13px] text-dim">{today}</p>

      {summary.isError && (
        <div role="alert" className="mb-4 flex items-center gap-3 text-sm text-red-600">
          {t("today.loadError")}
          <Button variant="outline" size="sm" onClick={() => void summary.refetch()}>
            {t("today.retry")}
          </Button>
        </div>
      )}

      {summary.data !== undefined && (
        <div className="mb-[18px] grid grid-cols-[repeat(auto-fit,minmax(130px,1fr))] gap-2.5">
          {kpiCards(summary.data).map((card) => (
            <Kpi key={card.key} label={t(`today.kpi.${card.key}`)} value={card.value} tone={card.tone} />
          ))}
        </div>
      )}
      {summary.isPending && !summary.isError && <p className="mb-4 text-sm text-dim">{t("today.loading")}</p>}

      <div className="grid grid-cols-[repeat(auto-fit,minmax(340px,1fr))] items-start gap-4">
        <Panel title={t("today.deadline.title")}>
          <p className="text-sm text-dim">{t("today.deadline.empty")}</p>
        </Panel>
        <Panel title={t("today.notices.title")}>
          <p className="text-sm text-dim">{t("today.notices.empty")}</p>
        </Panel>
      </div>
    </PageFrame>
  );
}

const VALUE_TONE: Record<KpiTone, string> = { default: "", pink: "text-[#E5226F]", amber: "text-[#B54708]" };

/** Prototype `.kc`: white card, 13px label, 28px number. Tone colours the number only. */
function Kpi({ label, value, tone }: { readonly label: string; readonly value: number; readonly tone: KpiTone }) {
  return (
    <div className="rounded-xl border border-rule bg-canvas px-4 py-3.5">
      <div className="text-[13px] text-[#666666]">{label}</div>
      <div className={`mt-1 text-[28px] leading-[1.2] font-bold tabular-nums ${VALUE_TONE[tone]}`}>{value}</div>
    </div>
  );
}
