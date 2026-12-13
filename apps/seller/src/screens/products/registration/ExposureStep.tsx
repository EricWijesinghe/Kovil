import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useAuth } from "../../../auth";
import { EXPOSURE_GROUP_KEYS, EXPOSURE_GROUPS, tagProblem, togglePick, type RegExposure } from "../../../registration/exposureRules";
import { useRegistration } from "../../../registration/RegistrationContext";
import { submitErrorKey } from "../../../registration/registrationRules";
import { registerProduct } from "../../../registration/submitRegistration";
import { useCategorySchema } from "../../../registration/useRegSave";
import { useT } from "../../../i18n";
import { Field, TextInput } from "../../../ui/Field";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

/**
 * Prototype s-reg-6 (S-11): style, season, target gender, age group, body type and material chips plus
 * tags, the recommender's preference-match inputs. 등록하기 saves, writes the attributes and submits; the
 * automatic check decides between the two s-reg-done outcomes.
 */
export function ExposureStep() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const { draft, update } = useRegistration();
  const schema = useCategorySchema(draft.basic.categorySlug);
  const [exposure, setExposure] = useState<RegExposure>(draft.exposure);
  const [busy, setBusy] = useState(false);
  const [failure, setFailure] = useState<string | undefined>(undefined);

  const tags = tagProblem(exposure.tags);
  const canSubmit = !busy && tags === null && schema.isSuccess && session !== null;

  const submit = async () => {
    if (!canSubmit) return;
    setBusy(true);
    setFailure(undefined);
    update({ exposure });
    try {
      const outcome = await registerProduct({
        session: session!,
        draft: { ...draft, exposure },
        specs: schema.data.attributes,
        onCreated: (id) => update({ productId: id }),
      });
      update({ outcome });
      void navigate({ to: "/products/new/done" });
    } catch (err) {
      setFailure(t(`registration.submit.${submitErrorKey(err)}`));
      setBusy(false);
    }
  };

  return (
    <RegPage step={5}>
      <Panel>
        <div className="grid grid-cols-2 gap-x-6">
          {EXPOSURE_GROUP_KEYS.map((group) => (
            <div key={group} className="mb-3">
              <p className="mb-1.5 text-[13px] font-semibold">{t(`registration.exposure.group.${group}`)}</p>
              <div className="flex flex-wrap gap-1.5" role="group" aria-label={t(`registration.exposure.group.${group}`)}>
                {EXPOSURE_GROUPS[group].map((value) => {
                  const on = exposure.picks[group].includes(value);
                  return (
                    <button
                      key={value}
                      type="button"
                      aria-pressed={on}
                      onClick={() => setExposure((e) => togglePick(e, group, value))}
                      className={`h-8 rounded-full border px-3 text-xs font-semibold ${on ? "border-ink bg-ink text-white" : "border-[#dddddd] bg-white text-ink"}`}
                    >
                      {t(`registration.exposure.option.${group}.${value}`)}
                    </button>
                  );
                })}
              </div>
            </div>
          ))}
        </div>
        <Field label={t("registration.exposure.tags")} hint={t("registration.exposure.tagsHelp")} error={tags === null ? undefined : t(`registration.exposure.tagProblem.${tags}`)}>
          <TextInput value={exposure.tags} invalid={tags !== null} placeholder={t("registration.exposure.tagsPlaceholder")} onChange={(e) => setExposure((x) => ({ ...x, tags: e.target.value }))} />
        </Field>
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
