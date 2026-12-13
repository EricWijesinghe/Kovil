import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import type { AttributeSpec } from "../../../registration/registrationApi";
import { useRegistration } from "../../../registration/RegistrationContext";
import { missingRequiredAttributes } from "../../../registration/registrationRules";
import { useT } from "../../../i18n";
import { Field, TextInput } from "../../../ui/Field";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

/** Prototype s-reg-cosmetic: category labelling fields. A blank required field keeps the next step disabled. */
export function LabellingStep({ specs }: { readonly specs: readonly AttributeSpec[] }) {
  const { t, locale } = useT();
  const navigate = useNavigate();
  const { draft, update: updateDraft } = useRegistration();
  const [values, setValues] = useState<Readonly<Record<string, string>>>(draft.attributes);

  const missing = missingRequiredAttributes(specs, values);
  const set = (key: string, value: string) => setValues((prev) => ({ ...prev, [key]: value }));

  const next = () => {
    if (missing.length > 0) return;
    updateDraft({ attributes: values });
    void navigate({ to: "/products/new/4" });
  };

  return (
    <RegPage step={2} labelling>
      <Panel title={t("registration.labelling.title")}>
        <p className="mb-3 text-xs text-[#888888]">{t("registration.labelling.help")}</p>
        <div className="grid grid-cols-2 gap-x-4">
          {specs.map((spec) => (
            <Field key={spec.key} label={`${spec.label[locale] ?? spec.label.ko}${spec.required ? " *" : ""}`} hint={spec.legalBasis ?? undefined}>
              <AttributeInput spec={spec} value={values[spec.key] ?? ""} onChange={(v) => set(spec.key, v)} />
            </Field>
          ))}
        </div>
        {missing.length > 0 && (
          <p role="alert" className="mt-2 text-sm text-[#D92D20]">
            {t("registration.labelling.missing", { count: missing.length })}
          </p>
        )}
      </Panel>
      <RegFooter onPrev={() => void navigate({ to: "/products/new/2" })} onNext={next} nextDisabled={missing.length > 0} />
    </RegPage>
  );
}

function AttributeInput({ spec, value, onChange }: { readonly spec: AttributeSpec; readonly value: string; readonly onChange: (v: string) => void }) {
  const { t } = useT();
  if (spec.valueType === "ENUM" || spec.valueType === "BOOL") {
    const options = spec.valueType === "BOOL" ? ["true", "false"] : spec.enumValues;
    return (
      <select className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm" value={value} onChange={(e) => onChange(e.target.value)}>
        <option value="">{t("registration.labelling.choose")}</option>
        {options.map((o) => (
          <option key={o} value={o}>
            {spec.valueType === "BOOL" ? t(`registration.labelling.bool.${o}`) : o}
          </option>
        ))}
      </select>
    );
  }
  if (spec.valueType === "LONG_TEXT") {
    return (
      <textarea
        className="min-h-[96px] w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 py-2 text-sm"
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
    );
  }
  return <TextInput value={value} onChange={(e) => onChange(e.target.value)} />;
}
