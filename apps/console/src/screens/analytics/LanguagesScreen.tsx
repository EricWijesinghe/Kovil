import { useQuery, useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { createAnalyticsApi, createReviewCsvApi, type NationalityShare } from "../../api/analytics";
import { createApiClient } from "../../api/client";
import { errorMessage } from "../../api/errors";
import { env } from "../../api/instance";
import { nationalityBarPercent } from "../../analytics/nationalityRules";
import { t } from "../../i18n/useT";
import { Gate } from "../../ui/Gate";
import { Button, Failed, Loading, Muted, PageTitle, Panel } from "../../ui/primitives";

const analyticsApi = createAnalyticsApi(createApiClient(env, navigator.language));
const reviewApi = createReviewCsvApi(env.apiBase);

export function LanguagesScreen() {
  return <Gate min="STAFF">{() => <LanguagesView />}</Gate>;
}

function LanguagesView() {
  const report = useQuery({
    queryKey: ["analytics-nationality"],
    queryFn: () => analyticsApi.nationality(),
  });

  return (
    <>
      <PageTitle>{t("lang.title")}</PageTitle>
      <Panel>
        <h2 className="mb-1 text-sm font-medium">{t("lang.signupShare")}</h2>
        <Muted>{t("lang.hint")}</Muted>
        {report.isPending ? <Loading label={t("c.loading")} /> : null}
        {report.isError ? <Failed message={errorMessage(report.error)} retryLabel={t("c.retry")} onRetry={() => void report.refetch()} /> : null}
        {report.data && report.data.nationalities.length === 0 ? <Muted>{t("lang.empty")}</Muted> : null}
        {report.data ? (
          <ul className="mt-3 flex flex-col gap-2">
            {report.data.nationalities.map((row) => (
              <ShareRow key={row.code} row={row} />
            ))}
          </ul>
        ) : null}
      </Panel>
      <Gate min="ADMIN">{() => <ReviewPanel />}</Gate>
    </>
  );
}

/** Bar width is the share of declared sign-ups; above 10% gets the highlight and the add-target chip. */
function ShareRow({ row }: { row: NationalityShare }) {
  const pct = (row.share * 100).toFixed(1);
  return (
    <li className="flex items-center gap-3 text-sm">
      <span className="w-12 font-medium">{row.code}</span>
      <div className="h-3 flex-1 rounded bg-black/[0.05]">
        <div
          role="meter"
          aria-label={t("lang.shareLabel", { code: row.code, pct })}
          aria-valuenow={Number(pct)}
          aria-valuemin={0}
          aria-valuemax={100}
          className={`h-3 rounded ${row.highlighted ? "bg-red-500" : "bg-sky-400"}`}
          style={{ width: nationalityBarPercent(row.share) }}
        />
      </div>
      <span className="w-16 text-right">{pct}%</span>
      <span className="w-20 text-right">{row.signups}</span>
      {row.highlighted ? (
        <span className="rounded-full bg-red-500/10 px-2 py-0.5 text-xs text-red-500">{t("lang.addTarget")}</span>
      ) : null}
    </li>
  );
}

/** Export pending English keys as CSV, then upload the translated file back for review. */
function ReviewPanel() {
  const [locale, setLocale] = useState("ko");
  const [notice, setNotice] = useState("");
  const exportCsv = useMutation({
    mutationFn: () => reviewApi.exportCsv(locale),
    onSuccess: (csv) => {
      const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
      const a = document.createElement("a");
      a.href = url;
      a.download = `pending-${locale}.csv`;
      a.click();
      URL.revokeObjectURL(url);
    },
    onError: (e) => setNotice(errorMessage(e)),
  });
  const upload = useMutation({
    mutationFn: async (file: File) => reviewApi.upload(locale, await file.text()),
    onSuccess: (r) => setNotice(t("lang.uploaded", { accepted: r.accepted, skipped: r.skipped })),
    onError: (e) => setNotice(errorMessage(e)),
  });

  return (
    <Panel>
      <h2 className="mb-2 text-sm font-medium">{t("lang.review")}</h2>
      <div className="flex flex-wrap items-end gap-3">
        <label className="flex flex-col text-sm">
          {t("lang.locale")}
          <input value={locale} onChange={(e) => setLocale(e.target.value.trim().toLowerCase())} maxLength={2} className="w-20 rounded bg-black/[0.05] p-2" />
        </label>
        <Button variant="ghost" onClick={() => exportCsv.mutate()} disabled={exportCsv.isPending}>
          {t("lang.download")}
        </Button>
        <label className="flex flex-col text-sm">
          {t("lang.upload")}
          <input
            type="file"
            accept=".csv,text/csv"
            aria-label={t("lang.upload")}
            disabled={upload.isPending}
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) upload.mutate(file);
            }}
          />
        </label>
      </div>
      {notice ? <p role="status" className="mt-3 text-sm">{notice}</p> : null}
    </Panel>
  );
}
