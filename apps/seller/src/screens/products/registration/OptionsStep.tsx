import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useRegistration } from "../../../registration/RegistrationContext";
import { REG_COLOR_MAX, REG_SIZE_MAX, variantProblem, type RegVariant } from "../../../registration/registrationRules";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

const EMPTY_ROW: RegVariant = { size: "", color: "", stock: "0" };

/** Prototype s-reg-2 options: one row per size and colour. Colour names are free text; the server maps them to the standard list. */
export function OptionsStep() {
  const { t } = useT();
  const navigate = useNavigate();
  const { draft, update: updateDraft } = useRegistration();
  const [rows, setRows] = useState<readonly RegVariant[]>(draft.variants.length > 0 ? draft.variants : [EMPTY_ROW]);
  const [attempted, setAttempted] = useState(false);

  const problem = variantProblem(rows);
  const showProblem = attempted && problem !== null;

  const update = (index: number, patch: Partial<RegVariant>) =>
    setRows((prev) => prev.map((row, i) => (i === index ? { ...row, ...patch } : row)));
  const remove = (index: number) => setRows((prev) => prev.filter((_, i) => i !== index));

  const next = () => {
    setAttempted(true);
    if (problem !== null) return;
    updateDraft({ variants: rows });
    void navigate({ to: "/products/new/3" });
  };

  return (
    <RegPage step={1}>
      <Panel title={t("registration.options.title")}>
        <p className="mb-3 text-xs text-[#888888]">{t("registration.options.help")}</p>
        <table className="w-full border-collapse text-left text-sm">
          <thead>
            <tr className="text-xs text-[#666666]">
              <th className="px-2 py-2 font-semibold">{t("registration.options.size")}</th>
              <th className="px-2 py-2 font-semibold">{t("registration.options.color")}</th>
              <th className="px-2 py-2 font-semibold">{t("registration.options.stock")}</th>
              <th className="px-2 py-2" />
            </tr>
          </thead>
          <tbody>
            {rows.map((row, index) => (
              <tr key={index}>
                <td className="px-2 py-1">
                  <input
                    aria-label={t("registration.options.size")}
                    maxLength={REG_SIZE_MAX}
                    className="h-9 w-full rounded-lg border border-[#dddddd] px-2"
                    value={row.size}
                    onChange={(e) => update(index, { size: e.target.value })}
                  />
                </td>
                <td className="px-2 py-1">
                  <input
                    aria-label={t("registration.options.color")}
                    maxLength={REG_COLOR_MAX}
                    className="h-9 w-full rounded-lg border border-[#dddddd] px-2"
                    value={row.color}
                    onChange={(e) => update(index, { color: e.target.value })}
                  />
                </td>
                <td className="px-2 py-1">
                  <input
                    aria-label={t("registration.options.stock")}
                    inputMode="numeric"
                    className="h-9 w-24 rounded-lg border border-[#dddddd] px-2 text-right"
                    value={row.stock}
                    onChange={(e) => update(index, { stock: e.target.value })}
                  />
                </td>
                <td className="px-2 py-1 text-right">
                  <Button variant="outline" size="sm" onClick={() => remove(index)} disabled={rows.length === 1}>
                    {t("registration.options.remove")}
                  </Button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        <div className="mt-3">
          <Button variant="outline" size="sm" onClick={() => setRows((prev) => [...prev, EMPTY_ROW])}>
            {t("registration.options.add")}
          </Button>
        </div>
        {showProblem && (
          <p role="alert" className="mt-3 text-sm text-[#D92D20]">
            {t(`registration.options.problem.${problem}`)}
          </p>
        )}
      </Panel>
      <RegFooter
        onPrev={() => void navigate({ to: "/products/new" })}
        onNext={next}
        saveDraft={() => (problem === null ? { ...draft, variants: rows } : draft)}
      />
    </RegPage>
  );
}
