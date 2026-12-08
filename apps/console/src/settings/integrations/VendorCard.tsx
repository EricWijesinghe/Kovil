import { useId, useState } from "react";
import { Badge } from "../../ui/primitives";
import { LOCALE, t } from "../../i18n/useT";
import type { Capabilities } from "../schema/types";
import type { ChangeRequest, Integration, IntegrationField, LastTest } from "./integrationsApi";
import {
  canApply, canWrite, isJsonField, maskSecret, needsLiveConfirm, parseValueInput, pendingFor, proposedDisplay, statusKey, statusTone, valueText,
} from "./integrations";
import { LiveConfirm } from "./LiveConfirm";
import { CARD, DANGER_BTN, GHOST_BTN, INPUT, PRIMARY_BTN } from "./styles";

/** Resolves true when the change request was created, so editors can reset their drafts. */
export type ProposeFn = (field: IntegrationField, value: unknown) => Promise<boolean>;

export interface VendorCardProps {
  vendor: Integration;
  caps: Capabilities;
  pending: readonly ChangeRequest[];
  now: number;
  /** Fresh result from this session's test click; falls back to vendor.lastTest. */
  testResult: LastTest | null;
  testing: boolean;
  busy: boolean;
  onTest: () => void;
  onPropose: ProposeFn;
  onApply: (id: string) => void;
}

const formatAt = (iso: string): string => {
  const d = new Date(iso);
  return Number.isNaN(d.getTime()) ? iso : d.toLocaleString(LOCALE);
};

const fieldLabel = (f: IntegrationField): string => t(`cc.integrations.field.${f.name}`);

/** One vendor: status tag, connection test, and one row per credential/config field. */
export function VendorCard(props: VendorCardProps) {
  const { vendor, caps } = props;
  const headingId = useId();
  const result = props.testResult ?? vendor.lastTest;
  const anyWrite = vendor.fields.some((f) => canWrite(caps, f.key));
  return (
    <section aria-labelledby={headingId} className={CARD}>
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <h2 id={headingId} className="text-lg font-semibold text-[#1D1D1F]">{vendor.label}</h2>
          <Badge label={t(statusKey(vendor.status))} tone={statusTone(vendor.status)} />
        </div>
        <button type="button" className={GHOST_BTN} disabled={props.testing} onClick={props.onTest}
          aria-label={t("cc.integrations.testFor", { vendor: vendor.label })}>
          {props.testing ? t("cc.integrations.testing") : t("cc.integrations.test")}
        </button>
      </header>
      {result ? (
        <p role="status" className={`mt-2 text-sm ${result.ok ? "text-success" : "text-danger"}`}>
          {result.ok ? t("cc.integrations.testOk") : t("cc.integrations.testFail")}
          {result.message ? `: ${result.message}` : ""} <span className="text-dim">({formatAt(result.checkedAt)})</span>
        </p>
      ) : null}
      {anyWrite ? <p className="mt-2 text-xs text-dim">{t("cc.integrations.criticalNote")}</p> : null}
      <ul className="mt-4 flex flex-col divide-y divide-[rgba(60,60,67,0.12)]">
        {vendor.fields.map((f) => (
          <FieldRow key={f.key} field={f} vendorLabel={vendor.label} writable={canWrite(caps, f.key)}
            pending={pendingFor(props.pending, f.key)} now={props.now} busy={props.busy} onPropose={props.onPropose} onApply={props.onApply} />
        ))}
      </ul>
    </section>
  );
}

interface RowProps {
  field: IntegrationField;
  vendorLabel: string;
  writable: boolean;
  pending: readonly ChangeRequest[];
  now: number;
  busy: boolean;
  onPropose: ProposeFn;
  onApply: (id: string) => void;
}

function FieldRow(props: RowProps) {
  const { field } = props;
  return (
    <li className="flex flex-col gap-2 py-3">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <span className="text-sm font-medium text-[#1D1D1F]">
          {fieldLabel(field)}
          {field.required ? <span className="ms-1 text-xs text-dim">{t("cc.integrations.required")}</span> : null}
        </span>
        <CurrentValue field={field} />
      </div>
      {field.updatedAt ? (
        <span className="text-xs text-dim">{t("cc.integrations.updated", { at: formatAt(field.updatedAt), by: field.updatedBy ?? "-" })}</span>
      ) : null}
      {props.writable ? <Editor {...props} /> : null}
      {props.pending.map((cr) => (
        <PendingRow key={cr.id} request={cr} field={field} now={props.now} busy={props.busy} writable={props.writable} onApply={props.onApply} />
      ))}
    </li>
  );
}

function CurrentValue({ field }: { field: IntegrationField }) {
  if (field.kind === "SECRET") {
    const masked = maskSecret(field);
    return <span className="font-mono text-sm">{masked ?? t("cc.integrations.notSet")}</span>;
  }
  if (field.kind === "BOOL") return <span className="text-sm">{field.value === true ? t("cc.integrations.on") : t("cc.integrations.off")}</span>;
  const text = valueText(field.value);
  if (!text) return <span className="text-sm text-dim">{t("cc.integrations.notSet")}</span>;
  return isJsonField(field) ? <pre className="max-w-full overflow-x-auto text-xs">{text}</pre> : <span className="font-mono text-sm">{text}</span>;
}

function Editor(props: RowProps) {
  const { field } = props;
  if (field.kind === "SECRET") return <SecretEditor {...props} />;
  if (field.kind === "BOOL") {
    const next = field.value !== true;
    return (
      <div>
        <button type="button" className={PRIMARY_BTN} disabled={props.busy} onClick={() => void props.onPropose(field, next)}
          aria-label={`${next ? t("cc.integrations.requestEnable") : t("cc.integrations.requestDisable")} ${props.vendorLabel}`}>
          {next ? t("cc.integrations.requestEnable") : t("cc.integrations.requestDisable")}
        </button>
      </div>
    );
  }
  if (field.kind === "ENUM") return <EnumEditor {...props} />;
  return <ValueEditor {...props} />;
}

function SecretEditor({ field, busy, onPropose }: RowProps) {
  const id = useId();
  const [draft, setDraft] = useState("");
  const [confirmClear, setConfirmClear] = useState(false);
  const submit = () => {
    const value = draft;
    setDraft(""); // never keep the plaintext around longer than the request
    if (value) void onPropose(field, value);
  };
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor={id} className="text-xs text-dim">{field.set ? t("cc.integrations.secret.replaceLabel") : t("cc.integrations.secret.setLabel")}</label>
      <div className="flex flex-wrap gap-2">
        <input id={id} type="password" autoComplete="off" spellCheck={false} value={draft} className={`${INPUT} max-w-sm flex-1`}
          onChange={(e) => setDraft(e.target.value)} />
        <button type="button" className={PRIMARY_BTN} disabled={busy || !draft} onClick={submit}>
          {field.set ? t("cc.integrations.secret.replace") : t("cc.integrations.secret.set")}
        </button>
        {field.set && !confirmClear ? (
          <button type="button" className={DANGER_BTN} disabled={busy} onClick={() => setConfirmClear(true)}>{t("cc.integrations.secret.clear")}</button>
        ) : null}
      </div>
      {confirmClear ? (
        <div role="group" aria-label={t("cc.integrations.secret.clearConfirm")} className="flex flex-wrap items-center gap-2">
          <span className="text-sm text-danger">{t("cc.integrations.secret.clearConfirm")}</span>
          <button type="button" className={GHOST_BTN} onClick={() => setConfirmClear(false)}>{t("cc.integrations.cancel")}</button>
          <button type="button" className={DANGER_BTN} disabled={busy}
            onClick={() => { setConfirmClear(false); void onPropose(field, ""); }}>{t("cc.integrations.secret.clearYes")}</button>
        </div>
      ) : null}
    </div>
  );
}

function EnumEditor({ field, vendorLabel, busy, onPropose }: RowProps) {
  const id = useId();
  const [draft, setDraft] = useState(String(field.value ?? ""));
  const [confirming, setConfirming] = useState(false);
  const unchanged = draft === String(field.value ?? "");
  const request = () => {
    if (needsLiveConfirm(field, draft)) setConfirming(true);
    else void onPropose(field, draft);
  };
  return (
    <div className="flex flex-wrap items-end gap-2">
      <label htmlFor={id} className="sr-only">{fieldLabel(field)}</label>
      <select id={id} value={draft} className={`${INPUT} max-w-xs`} onChange={(e) => setDraft(e.target.value)}>
        {(field.choices ?? []).map((c) => <option key={c} value={c}>{c}</option>)}
      </select>
      <button type="button" className={PRIMARY_BTN} disabled={busy || unchanged} onClick={request}>{t("cc.integrations.request")}</button>
      {confirming ? (
        <LiveConfirm vendorLabel={vendorLabel} onCancel={() => setConfirming(false)}
          onConfirm={() => { setConfirming(false); void onPropose(field, draft); }} />
      ) : null}
    </div>
  );
}

function ValueEditor({ field, busy, onPropose }: RowProps) {
  const id = useId();
  const json = isJsonField(field);
  const [draft, setDraft] = useState(valueText(field.value));
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const request = async () => {
    const parsed = parseValueInput(json, draft);
    if (!parsed.ok) {
      setErrorKey(parsed.errorKey);
      return;
    }
    setErrorKey(null);
    await onPropose(field, parsed.value);
  };
  const common = { id, value: draft, className: `${INPUT} max-w-lg`, "aria-invalid": errorKey !== null, spellCheck: false };
  return (
    <div className="flex flex-col gap-2">
      <label htmlFor={id} className="text-xs text-dim">{t("cc.integrations.newValue", { field: fieldLabel(field) })}</label>
      {json ? (
        <textarea {...common} rows={5} className={`${common.className} font-mono text-xs`} onChange={(e) => setDraft(e.target.value)} />
      ) : (
        <input {...common} type="text" autoComplete="off" onChange={(e) => setDraft(e.target.value)} />
      )}
      {errorKey ? <p role="alert" className="text-sm text-danger">{t(errorKey)}</p> : null}
      <div>
        <button type="button" className={PRIMARY_BTN} disabled={busy || draft === valueText(field.value)} onClick={() => void request()}>
          {t("cc.integrations.request")}
        </button>
      </div>
    </div>
  );
}

function PendingRow({ request, field, now, busy, writable, onApply }: {
  request: ChangeRequest; field: IntegrationField; now: number; busy: boolean; writable: boolean; onApply: (id: string) => void;
}) {
  const shown = proposedDisplay(field.kind, request.proposedValue);
  const proposed =
    shown.kind === "cleared" ? t("cc.integrations.pending.cleared")
    : shown.kind === "hidden" ? t("cc.integrations.pending.hidden")
    : shown.text;
  const ready = canApply(request, now);
  return (
    <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-black/[0.04] px-3 py-2 text-sm">
      <span>
        {t("cc.integrations.pending.label", { value: proposed })}{" "}
        <span className="text-dim">
          {ready ? t("cc.integrations.pending.ready") : t("cc.integrations.pending.waiting", { at: formatAt(request.applicableAt) })}
        </span>
      </span>
      {writable ? (
        <button type="button" className={PRIMARY_BTN} disabled={busy || !ready} onClick={() => onApply(request.id)}
          aria-label={`${t("cc.integrations.pending.apply")} ${fieldLabel(field)}`}>
          {t("cc.integrations.pending.apply")}
        </button>
      ) : null}
    </div>
  );
}
