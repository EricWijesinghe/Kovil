import { useState } from "react";
import type { SettingSpec } from "../schema/types";
import { CidrListWidget, ColorWidget, TemplateWidget } from "./widgets";
import { t } from "../../i18n/useT";

export interface FieldProps {
  id: string;
  spec: SettingSpec;
  value: unknown;
  disabled: boolean;
  onChange: (next: unknown) => void;
}

const FIELD_CLASS = "w-full rounded-xl border border-[rgba(60,60,67,0.16)] bg-white px-3 py-2 text-[#1D1D1F] focus-visible:outline-2 focus-visible:outline-[#1D1D1F]";
const NUMERIC = new Set(["INT", "DECIMAL", "PERCENT", "MONEY_KRW", "DURATION"]);

/** Schema-driven control for one spec. Custom widgets win over the type default. */
export function FieldRenderer(props: FieldProps) {
  const { spec } = props;
  if (spec.widget) return <WidgetField {...props} />;
  if (spec.type === "BOOL") return <BoolField {...props} />;
  if (NUMERIC.has(spec.type)) return <NumberField {...props} />;
  if (spec.type === "ENUM") return <EnumField {...props} />;
  if (spec.type === "JSON") return <JsonField {...props} />;
  if (spec.type === "SECRET_REF") return <SecretField {...props} />;
  return <TextField {...props} />;
}

function WidgetField({ id, spec, value, disabled, onChange }: FieldProps) {
  if (spec.widget === "COLOR") return <ColorWidget id={id} value={String(value ?? "")} disabled={disabled} onChange={onChange} />;
  if (spec.widget === "CIDR_LIST") return <CidrListWidget id={id} value={Array.isArray(value) ? value : []} disabled={disabled} onChange={onChange} />;
  return <TemplateWidget id={id} value={String(value ?? "")} disabled={disabled} maxChars={spec.maxChars} onChange={onChange} />;
}

function BoolField({ id, value, disabled, onChange }: FieldProps) {
  return (
    <input id={id} type="checkbox" role="switch" checked={value === true} disabled={disabled} className="h-6 w-11 cursor-pointer accent-[#1D1D1F]"
      onChange={(e) => onChange(e.target.checked)} />
  );
}

/** Empty input becomes NaN so validation blocks the save instead of silently writing 0. */
function NumberField({ id, spec, value, disabled, onChange }: FieldProps) {
  const step = spec.type === "DECIMAL" ? "any" : "1";
  return (
    <input id={id} type="number" inputMode="decimal" step={step} min={spec.min} max={spec.max} disabled={disabled}
      value={typeof value === "number" && Number.isFinite(value) ? value : ""} className={FIELD_CLASS}
      onChange={(e) => onChange(e.target.value === "" ? Number.NaN : Number(e.target.value))} />
  );
}

function EnumField({ id, spec, value, disabled, onChange }: FieldProps) {
  return (
    <select id={id} value={String(value ?? "")} disabled={disabled} className={FIELD_CLASS} onChange={(e) => onChange(e.target.value)}>
      {(spec.choices ?? []).map((c) => (
        <option key={c} value={c}>{c}</option>
      ))}
    </select>
  );
}

function TextField({ id, spec, value, disabled, onChange }: FieldProps) {
  return (
    <input id={id} type="text" maxLength={spec.maxChars} disabled={disabled} value={typeof value === "string" ? value : ""}
      className={FIELD_CLASS} onChange={(e) => onChange(e.target.value)} />
  );
}

/** JSON kept as text while editing; unparsable text is passed as undefined so validation rejects it. */
function JsonField({ id, value, disabled, onChange }: FieldProps) {
  const [text, setText] = useState(() => JSON.stringify(value ?? null, null, 2));
  return (
    <textarea id={id} rows={4} spellCheck={false} disabled={disabled} value={text} className={`${FIELD_CLASS} font-mono text-sm`}
      onChange={(e) => {
        setText(e.target.value);
        onChange(parseJson(e.target.value));
      }} />
  );
}

function parseJson(text: string): unknown {
  try {
    return JSON.parse(text) as unknown;
  } catch {
    return undefined;
  }
}

/** Presence only (spec 2.3): never shows or accepts the secret value. */
function SecretField({ id, value }: FieldProps) {
  const set = value === true || (typeof value === "string" && value.length > 0);
  return <p id={id} className="text-sm text-[#515157]">{set ? t("cc.secret.set") : t("cc.secret.notSet")}</p>;
}
