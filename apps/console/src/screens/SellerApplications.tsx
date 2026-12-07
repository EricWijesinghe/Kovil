import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { opsApi, type SellerApplication } from "../api/ops";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Muted, Panel, PageTitle, TextArea } from "../ui/primitives";
import { t } from "../i18n/useT";
import { canSubmitReason } from "../ops/opsRules";

const APPLICATIONS_KEY = ["ops-seller-applications"];

export function SellerApplicationsScreen() {
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("ops.apps.title")}</PageTitle>
        <CursorList
          queryKey={APPLICATIONS_KEY}
          fetchPage={(cursor) => opsApi.sellerApplications(cursor)}
          emptyLabel={t("ops.apps.empty")}
          renderItem={(app) => <ApplicationRow app={app} />}
        />
      </>
    )}</Gate>
  );
}

function ApplicationRow({ app }: { app: SellerApplication }) {
  const qc = useQueryClient();
  const [reason, setReason] = useState("");
  const m = useMutation({
    mutationFn: (job: () => Promise<unknown>) => job(),
    onSuccess: () => qc.invalidateQueries({ queryKey: APPLICATIONS_KEY }),
  });
  const busy = m.isPending;
  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <Badge label={t(`ops.appStatus.${app.status}`)} />
        <time dateTime={app.submittedAt} className="text-sm text-white/[0.74] tabular-nums">
          {new Date(app.submittedAt).toLocaleDateString()}
        </time>
      </div>
      {app.reviewNote ? <Muted>{app.reviewNote}</Muted> : null}
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      <div className="flex flex-col gap-2">
        <TextArea label={t("ops.apps.rejectReason")} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
        <div className="flex flex-wrap gap-2">
          <Button disabled={busy} onClick={() => m.mutate(() => opsApi.approveApplication(app.id))}>{t("ops.apps.approve")}</Button>
          <Button variant="danger" disabled={busy || !canSubmitReason(reason)} onClick={() => m.mutate(() => opsApi.rejectApplication(app.id, reason.trim()))}>
            {t("ops.apps.reject")}
          </Button>
        </div>
      </div>
    </Panel>
  );
}
