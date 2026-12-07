import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createTrustApi, type ReportDecision, type ReportView } from "../api/trust";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { canDecideReport, hasText } from "./trustRules";
import { SanctionPanel } from "./SanctionPanel";

const trustApi = createTrustApi(createApiClient(env, navigator.language));

export function TrustQueueScreen() {
  return (
    <Gate min="STAFF">
      {() => <TrustQueueView />}
    </Gate>
  );
}

function TrustQueueView() {
  const reports = useQuery({ queryKey: ["trust-reports"], queryFn: () => trustApi.reports() });

  return (
    <>
      <PageTitle>{t("trust.title")}</PageTitle>
      {reports.isPending ? <Loading label={t("c.loading")} /> : null}
      {reports.isError ? <Failed message={errorMessage(reports.error)} retryLabel={t("c.retry")} onRetry={() => void reports.refetch()} /> : null}
      {reports.data?.length === 0 ? <Muted>{t("trust.empty")}</Muted> : null}
      <ul className="flex flex-col gap-2">
        {(reports.data ?? []).map((r) => (
          <li key={r.id}>
            <ReportRow report={r} />
          </li>
        ))}
      </ul>
      <SanctionPanel />
    </>
  );
}

function ReportRow({ report }: { report: ReportView }) {
  const [note, setNote] = useState("");
  const qc = useQueryClient();
  const decide = useMutation({
    mutationFn: (decision: ReportDecision) => trustApi.decideReport(report.id, decision, note.trim()),
    onSuccess: () => void qc.invalidateQueries({ queryKey: ["trust-reports"] }),
  });
  const open = canDecideReport(report.status);

  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="text-sm tabular-nums">
          {t(`trust.target.${report.targetType}`)} · {report.targetId.slice(0, 8)} · {report.reason}
        </span>
        <Badge label={t(`trust.reportStatus.${report.status}`)} />
      </div>
      {open ? (
        <>
          <TextArea label={t("trust.note")} value={note} onChange={(e) => setNote(e.target.value)} />
          <div className="flex flex-wrap gap-2">
            <Button variant="ghost" disabled={decide.isPending || !hasText(note)} onClick={() => decide.mutate("DISMISS")}>
              {t("trust.dismiss")}
            </Button>
            <Button variant="danger" disabled={decide.isPending || !hasText(note)} onClick={() => decide.mutate("SANCTION")}>
              {t("trust.sanction")}
            </Button>
          </div>
        </>
      ) : null}
      {decide.isError ? <Failed message={errorMessage(decide.error)} retryLabel={t("c.retry")} onRetry={() => decide.reset()} /> : null}
    </Panel>
  );
}
