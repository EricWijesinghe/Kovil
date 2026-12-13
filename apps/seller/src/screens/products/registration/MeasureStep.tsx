import { useNavigate } from "@tanstack/react-router";
import { useState, type ReactNode } from "react";
import { useRegistration } from "../../../registration/RegistrationContext";
import { sizesMissingMeasure, uniqueSizes, type RegMeasure } from "../../../registration/registrationRules";
import { useT } from "../../../i18n";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

const EMPTY_MEASURE: RegMeasure = { chestCm: "", waistCm: "", lengthCm: "" };

const CELL = "h-9 w-24 rounded-lg border px-2 text-right";

/** Prototype s-reg-3: one measurement row per option size. Chest and length are required; a missing size blocks the next step. */
export function MeasureStep() {
  const { t } = useT();
  const navigate = useNavigate();
  const { draft, update: updateDraft } = useRegistration();
  const sizes = uniqueSizes(draft.variants);
  const [measures, setLocal] = useState<Readonly<Record<string, RegMeasure>>>(draft.measures);

  const missing = sizesMissingMeasure(sizes, measures);
  const set = (size: string, patch: Partial<RegMeasure>) =>
    setLocal((prev) => ({ ...prev, [size]: { ...(prev[size] ?? EMPTY_MEASURE), ...patch } }));

  const next = () => {
    if (missing.length > 0) return;
    updateDraft({ measures });
    void navigate({ to: "/products/new/4" });
  };

  return (
    <RegPage step={2}>
      <Panel title={t("registration.measure.title")}>
        <p className="mb-3 text-xs text-[#888888]">{t("registration.measure.help")}</p>
        {sizes.length === 0 ? (
          <p className="text-sm text-dim">{t("registration.measure.noSizes")}</p>
        ) : (
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              <tr className="text-xs text-[#666666]">
                <th className="px-2 py-2 font-semibold">{t("registration.options.size")}</th>
                <th className="px-2 py-2 font-semibold">{t("registration.measure.chest")} *</th>
                <th className="px-2 py-2 font-semibold">{t("registration.measure.waist")}</th>
                <th className="px-2 py-2 font-semibold">{t("registration.measure.length")} *</th>
              </tr>
            </thead>
            <tbody>
              {sizes.map((size) => {
                const row = measures[size] ?? EMPTY_MEASURE;
                const bad = missing.includes(size);
                return (
                  <tr key={size}>
                    <td className="px-2 py-1 font-semibold">{size}</td>
                    <MeasureCell label={t("registration.measure.chest")} value={row.chestCm} invalid={bad && row.chestCm.trim() === ""} onChange={(v) => set(size, { chestCm: v })} />
                    <MeasureCell label={t("registration.measure.waist")} value={row.waistCm} onChange={(v) => set(size, { waistCm: v })} />
                    <MeasureCell label={t("registration.measure.length")} value={row.lengthCm} invalid={bad && row.lengthCm.trim() === ""} onChange={(v) => set(size, { lengthCm: v })} />
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
        {missing.length > 0 && sizes.length > 0 && (
          <p role="alert" className="mt-3 text-sm text-[#D92D20]">
            {t("registration.measure.missing", { sizes: missing.join(", ") })}
          </p>
        )}
      </Panel>
      <RegFooter
        onPrev={() => void navigate({ to: "/products/new/2" })}
        onNext={next}
        nextDisabled={missing.length > 0 || sizes.length === 0}
      />
    </RegPage>
  );
}

function MeasureCell({
  label,
  value,
  invalid = false,
  onChange,
}: {
  readonly label: string;
  readonly value: string;
  readonly invalid?: boolean;
  readonly onChange: (value: string) => void;
}): ReactNode {
  return (
    <td className="px-2 py-1">
      <input
        aria-label={label}
        inputMode="decimal"
        className={`${CELL} ${invalid ? "border-[1.5px] border-[#F04438]" : "border-[#dddddd]"}`}
        value={value}
        onChange={(e) => onChange(e.target.value)}
      />
    </td>
  );
}
