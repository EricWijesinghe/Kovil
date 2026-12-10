import { Button, Loading, Txt, color, space } from "@kovil/ui";
import { useEffect, useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { ApiError } from "../../api/client";
import { newIdempotencyKey } from "../../api/commerce";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { RegistrationDone } from "./RegistrationDone";
import { RegistrationProgress } from "./RegistrationProgress";
import { emptyRegDraft, saveRegDraft, submitRegistration, type RegDraft } from "./regDraft";
import { advance, isLastStep } from "./registrationNav";
import { RegistrationRejected } from "./RegistrationRejected";
import { firstFixIndex, parseRejection, type RejectionReason } from "./rejection";
import { stepsFor } from "./registrationSteps";
import type { RegDraftSetter } from "./stepProps";

/**
 * Product registration shell: progress nav, the current step from stepsFor(draft), draft save on every
 * forward move, and a final submit. The idempotency key is created once per wizard, so a retried
 * create never makes a second product.
 */
export function RegistrationWizard() {
  const { t, addMessages } = useT();
  const { token } = useSession();
  const [strings, setStrings] = useState(false);
  const [index, setIndex] = useState(0);
  const [draft, setDraft] = useState<RegDraft>(emptyRegDraft);
  const [productId, setProductId] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  /** Id of the product once the automatic check passed (S-13); null until then. */
  const [doneId, setDoneId] = useState<string | null>(null);
  /** Every reason from the automatic check (S-13); set when the server refused the submit. */
  const [rejection, setRejection] = useState<RejectionReason[] | null>(null);
  const createKey = useRef(newIdempotencyKey());

  // Registration copy loads with this route, not in the home-route bundle (perf budget).
  useEffect(() => {
    let live = true;
    void Promise.all([
      import("@kovil/i18n/locales/pending/seller-reg-wizard-shell.en.json"),
      import("@kovil/i18n/locales/pending/seller-reg-wizard-shell.ko.json"),
      import("@kovil/i18n/locales/pending/seller-reg-size-measure-colour.en.json"),
      import("@kovil/i18n/locales/pending/seller-reg-size-measure-colour.ko.json"),
      import("@kovil/i18n/locales/pending/seller-reg-translation-images.en.json"),
      import("@kovil/i18n/locales/pending/seller-reg-translation-images.ko.json"),
    ]).then(([wizardEn, wizardKo, sizeEn, sizeKo, trEn, trKo]) => {
      if (!live) return;
      addMessages(
        [wizardEn.default, sizeEn.default, trEn.default],
        [wizardKo.default, sizeKo.default, trKo.default],
      );
      setStrings(true);
    });
    return () => {
      live = false;
    };
  }, [addMessages]);

  const set: RegDraftSetter = (k, v) => setDraft((d) => ({ ...d, [k]: v }));
  const steps = stepsFor(draft);
  const total = steps.length;
  const current = steps[index] ?? steps[0];
  if (!current) throw new Error("registration: no steps");
  // Errors show at once and keep the forward button disabled until the step is complete (s-reg-cosmetic).
  const pending = current.validate(draft);

  const run = async (work: () => Promise<void>) => {
    setBusy(true);
    setFailed(false);
    try {
      await work();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const saveDraft = () => run(async () => {
    const id = await saveRegDraft(token, productId, draft, createKey.current);
    if (id) setProductId(id);
  });

  const next = async () => {
    const result = advance(steps, index, draft);
    if (!result.ok) return;
    if (isLastStep(index, total)) return submit();
    await run(async () => {
      const id = await saveRegDraft(token, productId, draft, createKey.current);
      if (id) setProductId(id);
      setIndex(result.next);
    });
  };

  const submit = async () => {
    setBusy(true);
    setFailed(false);
    try {
      const id = await submitRegistration(token, productId, draft, createKey.current);
      setProductId(id);
      setDoneId(id);
    } catch (e) {
      if (e instanceof ApiError && e.code === "AUTO_CHECK_FAILED") setRejection(parseRejection(e.detail ?? ""));
      else setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  if (!strings) return <Loading />;
  if (doneId !== null) return <RegistrationDone productId={doneId} />;
  if (rejection !== null) {
    return (
      <RegistrationRejected
        reasons={rejection}
        onFix={() => {
          setIndex(firstFixIndex(steps.map((step) => step.id), rejection));
          setRejection(null);
        }}
      />
    );
  }

  return (
    <View style={{ gap: space.lg }}>
      <RegistrationProgress steps={steps} current={index} onJump={setIndex} />
      <current.Component draft={draft} set={set} productId={productId} />
      {pending.map((e) => <Txt key={e} variant="caption" tone={color.danger}>{t(`seller.reg.error.${e}`)}</Txt>)}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.reg.error.saveFailed")}</Txt> : null}
      <View style={styles.nav}>
        {index > 0 ? <Button label={t("seller.wizard.back")} kind="glass" onPress={() => setIndex(index - 1)} /> : <View />}
        <View style={styles.actions}>
          <Button label={t("seller.reg.saveDraft")} kind="glass" onPress={saveDraft} busy={busy} />
          <Button
            label={isLastStep(index, total) ? t("seller.reg.submit") : t("seller.wizard.next")}
            disabled={pending.length > 0}
            onPress={next}
            busy={busy}
          />
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  nav: { flexDirection: "row", gap: space.sm, justifyContent: "space-between", flexWrap: "wrap" },
  actions: { flexDirection: "row", gap: space.sm },
});
