import { Button, Txt, color, space } from "@kovil/ui";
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
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [done, setDone] = useState(false);
  /** Violation code from the automatic check (S-13); set when the server refused the submit. */
  const [rejection, setRejection] = useState<string | null>(null);
  const createKey = useRef(newIdempotencyKey());

  // Registration copy loads with this route, not in the home-route bundle (perf budget).
  useEffect(() => {
    let live = true;
    void Promise.all([
      import("@kovil/i18n/locales/pending/seller-reg-wizard-shell.en.json"),
      import("@kovil/i18n/locales/pending/seller-reg-wizard-shell.ko.json"),
      import("@kovil/i18n/locales/pending/seller-reg-size-measure-colour.en.json"),
      import("@kovil/i18n/locales/pending/seller-reg-size-measure-colour.ko.json"),
      import("@kovil/i18n/locales/pending/seller-reg-translation.en.json"),
      import("@kovil/i18n/locales/pending/seller-reg-translation.ko.json"),
      import("@kovil/i18n/locales/pending/seller-reg-images.en.json"),
      import("@kovil/i18n/locales/pending/seller-reg-images.ko.json"),
    ]).then(([wizardEn, wizardKo, sizeEn, sizeKo, transEn, transKo, imgEn, imgKo]) => {
      if (!live) return;
      addMessages([wizardEn.default, sizeEn.default, transEn.default, imgEn.default], [wizardKo.default, sizeKo.default, transKo.default, imgKo.default]);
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
    setErrors(result.ok ? [] : result.errors);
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
      setDone(true);
    } catch (e) {
      if (e instanceof ApiError && e.code === "AUTO_CHECK_FAILED") setRejection(e.detail ?? "");
      else setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  if (!strings) return null;
  if (done) return <RegistrationDone />;
  if (rejection !== null) {
    const fix = rejection.startsWith("LABEL_MISSING") ? steps.findIndex((s) => s.id === "cosmetic") : 0;
    return (
      <RegistrationRejected
        reason={rejection}
        onFix={() => {
          setRejection(null);
          setIndex(Math.max(fix, 0));
        }}
      />
    );
  }

  return (
    <View style={{ gap: space.lg }}>
      <RegistrationProgress steps={steps} current={index} onJump={setIndex} />
      <current.Component draft={draft} set={set} />
      {errors.map((e) => <Txt key={e} variant="caption" tone={color.danger}>{t(`seller.reg.error.${e}`)}</Txt>)}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.reg.error.saveFailed")}</Txt> : null}
      <View style={styles.nav}>
        {index > 0 ? <Button label={t("seller.wizard.back")} kind="glass" onPress={() => setIndex(index - 1)} /> : <View />}
        <View style={styles.actions}>
          <Button label={t("seller.reg.saveDraft")} kind="glass" onPress={saveDraft} busy={busy} />
          <Button label={isLastStep(index, total) ? t("seller.reg.submit") : t("seller.wizard.next")} onPress={next} busy={busy} />
        </View>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  nav: { flexDirection: "row", gap: space.sm, justifyContent: "space-between", flexWrap: "wrap" },
  actions: { flexDirection: "row", gap: space.sm },
});
