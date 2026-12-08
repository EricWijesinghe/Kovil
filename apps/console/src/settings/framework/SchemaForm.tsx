import type { Capabilities, SettingSpec } from "../schema/types";
import { labelKey, helpKey } from "../schema/types";
import { FieldRenderer } from "./FieldRenderer";
import { t } from "../../i18n/useT";

export interface SchemaFormProps {
  specs: readonly SettingSpec[];
  effective: Readonly<Record<string, unknown>>;
  drafts: Readonly<Record<string, unknown>>;
  caps: Capabilities;
  errors: Readonly<Record<string, string>>;
  onChange: (key: string, value: unknown) => void;
}

/** The effective value, or the drafted one when the user has changed it. */
export const valueOf = (spec: SettingSpec, effective: SchemaFormProps["effective"], drafts: SchemaFormProps["drafts"]): unknown =>
  spec.key in drafts ? drafts[spec.key] : (effective[spec.key] ?? spec.default);

/** Renders every spec the caller can read. Rows the caller cannot read are never rendered. */
export function SchemaForm({ specs, effective, drafts, caps, errors, onChange }: SchemaFormProps) {
  const visible = specs.filter((s) => caps[s.key]?.read === true);
  return (
    <div className="flex flex-col gap-4">
      {visible.map((spec) => {
        const id = `setting-${spec.key}`;
        const disabled = spec.readOnly === true || caps[spec.key]?.write !== true;
        return (
          <section key={spec.key} aria-labelledby={`${id}-label`} className="rounded-2xl bg-[#F5F5F7] p-4">
            <label id={`${id}-label`} htmlFor={id} className="block text-[15px] font-semibold text-[#1D1D1F]">
              {t(labelKey(spec.key))}
            </label>
            <p id={`${id}-help`} className="mb-2 text-sm text-[#515157]">{t(helpKey(spec.key))}</p>
            <FieldRenderer id={id} spec={spec} value={valueOf(spec, effective, drafts)} disabled={disabled}
              onChange={(next) => onChange(spec.key, next)} />
            {errors[spec.key] && <p role="alert" className="mt-1 text-sm text-[#C81E16]">{t(errors[spec.key] ?? "")}</p>}
          </section>
        );
      })}
    </div>
  );
}
