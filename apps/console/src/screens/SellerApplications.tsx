import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { opsApi, type KycDocumentLink, type KycSummary, type SellerApplication } from "../api/ops";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { withStepUp } from "../auth/stepUp";
import { useStepUp } from "../auth/StepUpModal";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { ReasonModal, type ReasonPreset } from "../ui/ReasonModal";
import { Badge, Button, Muted, Panel, PageTitle, TabBar } from "../ui/primitives";
import { t } from "../i18n/useT";
import {
  canApprove,
  documentLinkMsLeft,
  REJECT_REASON_PRESET_KEYS,
  REVIEW_CHECKLIST_KEYS,
  safeDocumentUrl,
  type ReviewCheck,
} from "../ops/opsRules";

const APPLICATIONS_KEY = ["ops-seller-applications"];
const DOC_TYPES = ["BUSINESS_REG", "SALES_REG", "BANK_BOOK"] as const;
type DocType = (typeof DOC_TYPES)[number];

/** Prototype a-sellers split pane: application list on the left, the selected application's documents and decision on the right. */
export function SellerApplicationsScreen() {
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("ops.apps.title")}</PageTitle>
        <ApplicationsPane />
      </>
    )}</Gate>
  );
}

/** The split pane alone; the sellers screen embeds it under its own title and tabs. */
export function ApplicationsPane() {
  const [selected, setSelected] = useState<SellerApplication | null>(null);
  return (
    <>
      <div className="grid gap-4 lg:grid-cols-2 lg:items-start">
        <div className="flex flex-col gap-2">
          <div className="grid grid-cols-[6rem_1fr_8rem_3rem] gap-3 px-3 text-xs text-faint">
            <span>{t("ops.apps.col.date")}</span>
            <span>{t("ops.apps.col.shop")}</span>
            <span>{t("ops.apps.col.bizReg")}</span>
            <span className="text-right">{t("ops.apps.col.docs")}</span>
          </div>
          <CursorList
            queryKey={APPLICATIONS_KEY}
            fetchPage={(cursor) => opsApi.sellerApplications(cursor)}
            emptyLabel={t("ops.apps.empty")}
            renderItem={(app) => (
              <ApplicationRow app={app} active={app.id === selected?.id} onSelect={() => setSelected(app)} />
            )}
          />
        </div>
        {selected ? (
          <ApplicationDetail key={selected.id} app={selected} onDone={() => setSelected(null)} />
        ) : (
          <Panel>
            <Muted>{t("ops.apps.pick")}</Muted>
          </Panel>
        )}
      </div>
    </>
  );
}

function ApplicationRow({ app, active, onSelect }: { app: SellerApplication; active: boolean; onSelect: () => void }) {
  const submitted = app.kyc.documents.filter((d) => d.status !== "NOT_PROVIDED" && d.status !== "NOT_STARTED").length;
  return (
    <button
      type="button"
      aria-pressed={active}
      onClick={onSelect}
      className={`grid w-full grid-cols-[6rem_1fr_8rem_3rem] items-center gap-3 rounded-xl border px-3 py-2.5 text-left text-sm ${
        active ? "border-hairline bg-[#fff8fb]" : "border-hairline bg-white"
      }`}
    >
      <time dateTime={app.submittedAt} className="tabular-nums text-dim">{new Date(app.submittedAt).toLocaleDateString()}</time>
      <span className="truncate font-medium">{app.shopName}</span>
      <span className="tabular-nums text-dim">{app.kyc.bizRegNoMasked}</span>
      <span className="text-right tabular-nums">{submitted}/{app.kyc.documents.length}</span>
    </button>
  );
}

function rejectPresets(): ReasonPreset[] {
  return REJECT_REASON_PRESET_KEYS.map((key) => ({
    label: t(`ops.apps.reasonPreset.${key}.label`),
    text: t(`ops.apps.reasonPreset.${key}.text`),
  }));
}

function ApplicationDetail({ app, onDone }: { app: SellerApplication; onDone: () => void }) {
  const qc = useQueryClient();
  const { prompt, modal } = useStepUp();
  const [docType, setDocType] = useState<DocType>("BUSINESS_REG");
  const [link, setLink] = useState<KycDocumentLink | null>(null);
  const [viewError, setViewError] = useState<string>();
  const [rejecting, setRejecting] = useState(false);
  const [checked, setChecked] = useState<ReadonlySet<ReviewCheck>>(new Set());
  const m = useMutation({
    mutationFn: (job: () => Promise<unknown>) => job(),
    onSuccess: () => {
      void qc.invalidateQueries({ queryKey: APPLICATIONS_KEY });
      onDone();
    },
  });
  const busy = m.isPending;
  const pickDoc = (type: DocType) => {
    setDocType(type);
    setLink(null);
    setViewError(undefined);
  };
  // The presigned link stops working at expiresAt; drop it then so staff ask for a fresh one.
  useEffect(() => {
    if (!link) return;
    const timer = setTimeout(() => setLink(null), documentLinkMsLeft(link.expiresAt, Date.now()));
    return () => clearTimeout(timer);
  }, [link]);
  const view = async () => {
    setViewError(undefined);
    try {
      const next = await withStepUp((token) => opsApi.applicationDocument(app.id, docType, token), prompt, api.stepUp);
      if (safeDocumentUrl(next.url)) setLink(next);
      else setViewError(t("ops.apps.kyc.failed"));
    } catch (e) {
      setViewError(errorMessage(e));
    }
  };
  return (
    <Panel className="flex flex-col gap-3">
      {modal}
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="font-semibold">{app.shopName}</span>
        <Badge label={t(`ops.appStatus.${app.status}`)} />
      </div>
      {app.reviewNote ? <Muted>{app.reviewNote}</Muted> : null}
      <TabBar
        label={t("ops.apps.kyc.docs")}
        value={docType}
        onChange={pickDoc}
        items={DOC_TYPES.map((d) => ({ key: d, text: t(`ops.apps.kyc.docType.${d}`) }))}
      />
      {link ? (
        <div className="flex flex-col gap-2">
          <img
            src={link.url}
            alt={t(`ops.apps.kyc.docType.${docType}`)}
            referrerPolicy="no-referrer"
            onError={() => setViewError(t("ops.apps.kyc.failed"))}
            className="max-h-[480px] w-full rounded-xl border border-hairline bg-white object-contain"
          />
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-dim">
            <span>{t("ops.apps.kyc.viewUntil", { time: new Date(link.expiresAt).toLocaleTimeString() })}</span>
            <a href={link.url} target="_blank" rel="noopener noreferrer" className="underline">{t("ops.apps.kyc.openNew")}</a>
          </div>
        </div>
      ) : (
        <Button variant="ghost" onClick={() => void view()}>{t("ops.apps.kyc.view")}</Button>
      )}
      {viewError ? <p role="alert" className="text-sm text-danger">{viewError}</p> : null}
      <KycBlock kyc={app.kyc} />
      <ReviewChecklist checked={checked} onChange={setChecked} />
      {m.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(m.error)}</p> : null}
      <div className="flex flex-wrap gap-2">
        <Button disabled={busy || !canApprove(checked)} onClick={() => m.mutate(() => opsApi.approveApplication(app.id))}>{t("ops.apps.approve")}</Button>
        <Button variant="danger" disabled={busy} onClick={() => setRejecting(true)}>{t("ops.apps.reject")}</Button>
      </div>
      {rejecting ? (
        <ReasonModal
          title={`${t("ops.apps.rejectTitle")} · ${app.shopName}`}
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

/** IR 관-06: staff confirm each onboarding check before 승인 unlocks. */
function ReviewChecklist({ checked, onChange }: { checked: ReadonlySet<ReviewCheck>; onChange: (next: ReadonlySet<ReviewCheck>) => void }) {
  const toggle = (key: ReviewCheck, on: boolean) => {
    const next = new Set(checked);
    if (on) next.add(key);
    else next.delete(key);
    onChange(next);
  };
  return (
    <fieldset className="flex flex-col gap-1.5 rounded-xl border border-hairline p-3 text-sm">
      <legend className="px-1 text-xs font-semibold text-dim">{t("ops.apps.check.title")}</legend>
      {REVIEW_CHECKLIST_KEYS.map((key) => (
        <label key={key} className="flex items-center gap-2">
          <input type="checkbox" checked={checked.has(key)} onChange={(e) => toggle(key, e.target.checked)} />
          {t(`ops.apps.check.${key}`)}
        </label>
      ))}
      {canApprove(checked) ? null : <Muted>{t("ops.apps.check.hint")}</Muted>}
    </fieldset>
  );
}
