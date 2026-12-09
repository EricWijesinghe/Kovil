import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { opsApi, type KycDocType, type KycSummary, type SellerApplication } from "../api/ops";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { ReasonModal, type ReasonPreset } from "../ui/ReasonModal";
import { Badge, Button, Muted, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";
import { REJECT_REASON_PRESET_KEYS } from "../ops/opsRules";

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

function rejectPresets(): ReasonPreset[] {
  return REJECT_REASON_PRESET_KEYS.map((key) => ({
    label: t(`ops.apps.reasonPreset.${key}.label`),
    text: t(`ops.apps.reasonPreset.${key}.text`),
  }));
}

function ApplicationRow({ app }: { app: SellerApplication }) {
  const qc = useQueryClient();
  const [rejecting, setRejecting] = useState(false);
  const [refusingDoc, setRefusingDoc] = useState<KycDocType | null>(null);
  const m = useMutation({
    mutationFn: (job: () => Promise<unknown>) => job(),
    onSuccess: () => qc.invalidateQueries({ queryKey: APPLICATIONS_KEY }),
  });
  const busy = m.isPending;
  const isOpen = app.status === "REQUESTED" || app.status === "VERIFYING";
  const refusable = app.kyc.documents.filter((d) => d.type === "BUSINESS_REG" || d.type === "SALES_REG");
  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <Badge label={t(`ops.appStatus.${app.status}`)} />
        <time dateTime={app.submittedAt} className="text-sm text-dim tabular-nums">
          {new Date(app.submittedAt).toLocaleDateString()}
        </time>
      </div>
      {app.reviewNote ? <Muted>{app.reviewNote}</Muted> : null}
      <KycBlock kyc={app.kyc} />
      {isOpen ? (
        <div className="flex flex-wrap gap-2">
          {refusable.map((d) => (
            <Button key={d.type} variant="danger" disabled={busy} onClick={() => setRefusingDoc(d.type)}>
              {t("ops.apps.refuseDoc")}: {t(`ops.apps.kyc.docType.${d.type}`)}
            </Button>
          ))}
        </div>
      ) : null}
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      <div className="flex flex-wrap gap-2">
        <Button disabled={busy} onClick={() => m.mutate(() => opsApi.approveApplication(app.id))}>{t("ops.apps.approve")}</Button>
        <Button variant="danger" disabled={busy} onClick={() => setRejecting(true)}>{t("ops.apps.reject")}</Button>
      </div>
      {rejecting ? (
        <ReasonModal
          title={t("ops.apps.rejectTitle")}
          body={t("ops.apps.rejectBody")}
          confirmLabel={t("ops.apps.reject")}
          presets={rejectPresets()}
          onConfirm={(reason) => {
            setRejecting(false);
            m.mutate(() => opsApi.rejectApplication(app.id, reason));
          }}
          onCancel={() => setRejecting(false)}
        />
      ) : null}
      {refusingDoc ? (
        <ReasonModal
          title={t("ops.apps.refuseDocTitle")}
          body={t("ops.apps.refuseDocBody")}
          confirmLabel={t("ops.apps.refuseDoc")}
          presets={rejectPresets()}
          onConfirm={(reason) => {
            const docType = refusingDoc;
            setRefusingDoc(null);
            m.mutate(() => opsApi.rejectDocument(app.id, docType, reason));
          }}
          onCancel={() => setRefusingDoc(null)}
        />
      ) : null}
    </Panel>
  );
}

export function KycBlock({ kyc }: { kyc: KycSummary }) {
  return (
    <dl className="grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
      <dt className="text-dim">{t("ops.apps.kyc.level")}</dt>
      <dd><Badge label={kyc.level} /></dd>
      <dt className="text-dim">{t("ops.apps.kyc.bizReg")}</dt>
      <dd className="tabular-nums">{kyc.bizRegNoMasked}</dd>
      <dt className="text-dim">{t("ops.apps.kyc.salesReg")}</dt>
      <dd className="tabular-nums">{kyc.salesRegNo ?? t("ops.apps.kyc.salesRegNone")}</dd>
      <dt className="text-dim">{t("ops.apps.kyc.docs")}</dt>
      <dd className="flex flex-col gap-0.5">
        {kyc.documents.map((d) => (
          <span key={d.type}>
            {t(`ops.apps.kyc.docType.${d.type}`)}: {t(`ops.apps.kyc.docStatus.${d.status}`)}
          </span>
        ))}
      </dd>
    </dl>
  );
}
