import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { opsApi, type ReportView, type ReviewVisibility } from "../api/ops";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Muted, Panel, PageTitle, TextArea } from "../ui/primitives";
import { t } from "../i18n/useT";
import { canSubmitReason } from "../ops/opsRules";

const REPORTS_KEY = ["ops-reports"];

export function ReviewReportsScreen() {
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("ops.reports.title")}</PageTitle>
        <CursorList
          queryKey={REPORTS_KEY}
          fetchPage={(cursor) => opsApi.reports(cursor)}
          emptyLabel={t("ops.reports.empty")}
          renderItem={(report) => <ReportRow report={report} />}
        />
      </>
    )}</Gate>
  );
}

function ReportRow({ report: r }: { report: ReportView }) {
  const qc = useQueryClient();
  const m = useMutation({
    mutationFn: (job: () => Promise<unknown>) => job(),
    onSuccess: () => qc.invalidateQueries({ queryKey: REPORTS_KEY }),
  });
  const busy = m.isPending;
  const isOpen = r.status === "OPEN";
  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <Badge label={t(`ops.reason.${r.reason}`)} tone="danger" />
        <Badge label={t(`ops.reportStatus.${r.status}`)} />
        <Badge label={t(`ops.reviewStatus.${r.review.status}`)} tone={r.review.status === "HIDDEN" ? "danger" : "success"} />
      </div>
      <p className="whitespace-pre-wrap text-ink">{r.review.title ? `${r.review.title} — ` : ""}{r.review.body}</p>
      {r.detail ? <Muted>{r.detail}</Muted> : null}
      {r.review.status === "HIDDEN" ? <Muted>{t("ops.reports.holdNotice")}</Muted> : null}
      <div className="flex flex-col gap-1">
        <span className="text-sm font-medium text-ink">{t("ops.reports.appealTitle")}</span>
        {r.appeal ? <p className="whitespace-pre-wrap text-ink">{r.appeal.body}</p> : <Muted>{t("ops.reports.noAppeal")}</Muted>}
      </div>
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      {isOpen ? (
        <div className="flex flex-wrap gap-2">
          <Button disabled={busy} onClick={() => m.mutate(() => opsApi.resolveReport(r.id, "UPHOLD"))}>{t("ops.reports.uphold")}</Button>
          <Button variant="ghost" disabled={busy} onClick={() => m.mutate(() => opsApi.resolveReport(r.id, "DISMISS"))}>
            {t("ops.reports.dismiss")}
          </Button>
        </div>
      ) : null}
      <ModerationControl
        status={r.review.status}
        busy={busy}
        onMove={(status, reason) => m.mutate(() => opsApi.moderateReview(r.review.id, status, reason))}
      />
    </Panel>
  );
}

function ModerationControl({
  status,
  busy,
  onMove,
}: {
  status: ReviewVisibility;
  busy: boolean;
  onMove: (status: ReviewVisibility, reason?: string) => void;
}) {
  const [reason, setReason] = useState("");
  if (status === "HIDDEN") {
    return (
      <Button variant="ghost" disabled={busy} onClick={() => onMove("PUBLISHED")}>
        {t("ops.reports.restore")}
      </Button>
    );
  }
  return (
    <div className="flex flex-col gap-2">
      <TextArea label={t("ops.reports.hideReason")} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
      <Button variant="danger" disabled={busy || !canSubmitReason(reason)} onClick={() => onMove("HIDDEN", reason.trim())}>
        {t("ops.reports.hide")}
      </Button>
    </div>
  );
}
