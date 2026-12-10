import { useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { useRegistration } from "../../../registration/RegistrationContext";
import { basicProblem, REG_TITLE_MAX } from "../../../registration/registrationRules";
import { useT } from "../../../i18n";
import { Field, TextInput } from "../../../ui/Field";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";

/** Prototype s-reg-5. The English title is machine-translated when the draft is saved, so this step edits the Korean title that drives it. */
export function TitleStep() {
  const { t } = useT();
  const navigate = useNavigate();
  const { draft, update } = useRegistration();
  const [title, setTitle] = useState(draft.basic.title);
  const [attempted, setAttempted] = useState(false);

  const problem = basicProblem({ ...draft.basic, title });
  const titleProblem = problem === "title" || problem === "titleTooLong" ? problem : null;
  const error = attempted && titleProblem !== null ? t(`registration.basic.problem.${titleProblem}`) : undefined;

  const next = () => {
    setAttempted(true);
    if (titleProblem !== null) return;
    update({ basic: { ...draft.basic, title: title.trim() } });
    void navigate({ to: "/products/new/6" });
  };

  return (
    <RegPage step={4}>
      <Panel title={t("registration.titleStep.title")}>
        <Field label={`${t("registration.basic.titleLabel")} *`} error={error} hint={t("registration.titleStep.help")}>
          <TextInput value={title} maxLength={REG_TITLE_MAX} invalid={error !== undefined} onChange={(e) => setTitle(e.target.value)} />
        </Field>
        <p className="mt-2 text-xs text-[#888888]">{t("registration.titleStep.note")}</p>
      </Panel>
      <RegFooter onPrev={() => void navigate({ to: "/products/new/4" })} onNext={next} />
    </RegPage>
  );
}
