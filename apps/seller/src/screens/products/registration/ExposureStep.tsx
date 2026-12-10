import { useQuery } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useAuth } from "../../../auth";
import { FITS, exposureProblem, type ExposureProblem, type RegExposure } from "../../../registration/exposureRules";
import { getAttributeSchema } from "../../../registration/registrationApi";
import { useRegistration } from "../../../registration/RegistrationContext";
import { submitErrorKey } from "../../../registration/registrationRules";
import { registerProduct } from "../../../registration/submitRegistration";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Field, TextInput } from "../../../ui/Field";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

/** Prototype s-reg-6. Submitting creates the draft, writes labelling attributes if the category has them, then submits. The server outcome decides what the next screen says. */
export function ExposureStep() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const { draft, update } = useRegistration();
  const [exposure, setExposure] = useState<RegExposure>(draft.exposure);
  const [attempted, setAttempted] = useState(false);
  const [busy, setBusy] = useState(false);
  const [failure, setFailure] = useState<string | undefined>(undefined);

  const schema = useQuery({
    queryKey: ["seller", "attribute-schema", draft.basic.categorySlug],
    queryFn: () => getAttributeSchema(session!, draft.basic.categorySlug),
    enabled: session !== null && draft.basic.categorySlug !== "",
  });

  const problem = exposureProblem(exposure);
  const shown = attempted ? problem : null;
  const set = (patch: Partial<RegExposure>) => setExposure((e) => ({ ...e, ...patch }));
  const canSubmit = !busy && schema.isSuccess && session !== null;

  const submit = async () => {
    setAttempted(true);
    if (problem !== null || !canSubmit) return;
    setBusy(true);
    setFailure(undefined);
    update({ exposure });
    try {
      const productId = await registerProduct({
        session: session!,
        draft: { ...draft, exposure },
        specs: schema.data?.attributes ?? [],
        onCreated: (id) => update({ productId: id }),
      });
      void navigate({ to: "/products/$productId/submitted", params: { productId } });
    } catch (err) {
      setFailure(t(`registration.submit.${submitErrorKey(err)}`));
      setBusy(false);
    }
  };

  return (
    <RegPage step={5}>
      <Panel title={t("registration.exposure.title")}>
        <div className="grid grid-cols-2 gap-x-4">
          <Field label={`${t("registration.exposure.price")} *`} error={errorFor(shown, "price", t)}>
            <TextInput inputMode="numeric" value={exposure.priceKrw} invalid={shown === "price"} onChange={(e) => set({ priceKrw: e.target.value })} />
          </Field>
          <Field label={t("registration.exposure.compareAt")} error={errorFor(shown, "compareAt", t)} hint={t("registration.exposure.compareAtHelp")}>
            <TextInput inputMode="numeric" value={exposure.compareAtKrw} invalid={shown === "compareAt"} onChange={(e) => set({ compareAtKrw: e.target.value })} />
          </Field>
          <Field label={`${t("registration.exposure.fit")} *`} error={errorFor(shown, "fit", t)}>
            <select className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm" value={exposure.fit} onChange={(e) => set({ fit: e.target.value })}>
              <option value="">{t("registration.exposure.choose")}</option>
              {FITS.map((fit) => (
                <option key={fit} value={fit}>
                  {t(`registration.exposure.fitLabel.${fit}`)}
                </option>
              ))}
            </select>
          </Field>
          <Field label={t("registration.exposure.origin")} error={errorFor(shown, "originCountry", t)} hint={t("registration.exposure.originHelp")}>
            <TextInput maxLength={2} value={exposure.originCountry} invalid={shown === "originCountry"} onChange={(e) => set({ originCountry: e.target.value.toUpperCase() })} />
          </Field>
        </div>
        <div className="mt-2">
          <p className="mb-1.5 text-[13px] font-semibold">{t("registration.exposure.stock")}</p>
          <table className="w-full border-collapse text-left text-sm">
            <tbody>
              {draft.variants.map((v) => (
                <tr key={`${v.size}-${v.color}`} className="border-t border-rule">
                  <td className="py-1.5">{v.size}</td>
                  <td className="py-1.5">{v.color}</td>
                  <td className="py-1.5 text-right">{v.stock}</td>
                </tr>
              ))}
            </tbody>
          </table>
          <Button variant="outline" size="sm" className="mt-2" onClick={() => void navigate({ to: "/products/new/2" })}>
            {t("registration.exposure.editOptions")}
          </Button>
        </div>
        {schema.isError && (
          <p role="alert" className="mt-3 text-sm text-[#D92D20]">
            {t("registration.attributeError")}
          </p>
        )}
        {failure !== undefined && (
          <p role="alert" className="mt-3 text-sm text-[#D92D20]">
            {failure}
          </p>
        )}
      </Panel>
      <RegFooter
        onPrev={() => void navigate({ to: "/products/new/5" })}
        onNext={() => void submit()}
        nextLabel={busy ? t("registration.submit.busy") : t("registration.submit.action")}
        nextDisabled={!canSubmit}
      />
    </RegPage>
  );
}

function errorFor(problem: ExposureProblem | null, key: ExposureProblem, t: (k: string) => string): string | undefined {
  return problem === key ? t(`registration.exposure.problem.${key}`) : undefined;
}
