import { Button, Txt, color, space } from "@kovil/ui";
import { useRef, useState } from "react";
import { StyleSheet, View } from "react-native";
import { newIdempotencyKey } from "../../api/commerce";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { RegistrationDone } from "./RegistrationDone";
import { RegistrationProgress } from "./RegistrationProgress";
import { emptyRegDraft, saveRegDraft, submitRegistration, type RegDraft } from "./regDraft";
import { advance, isLastStep } from "./registrationNav";
import { REG_STEPS } from "./registrationSteps";
import type { RegDraftSetter } from "./stepProps";

/**
 * Product registration shell: progress nav, the current step from REG_STEPS, draft save on every
 * forward move, and a final submit. The idempotency key is created once per wizard, so a retried
 * create never makes a second product.
 */
export function RegistrationWizard() {
  const { t } = useT();
  const { token } = useSession();
  const [index, setIndex] = useState(0);
  const [draft, setDraft] = useState<RegDraft>(emptyRegDraft);
  const [productId, setProductId] = useState<string | null>(null);
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const [done, setDone] = useState(false);
  const createKey = useRef(newIdempotencyKey());

  const set: RegDraftSetter = (k, v) => setDraft((d) => ({ ...d, [k]: v }));
  const total = REG_STEPS.length;
  const current = REG_STEPS[index] ?? REG_STEPS[0];
  if (!current) throw new Error("registration: REG_STEPS is empty");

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
    const result = advance(REG_STEPS, index, draft);
    setErrors(result.ok ? [] : result.errors);
    if (!result.ok) return;
    if (isLastStep(index, total)) return submit();
    await run(async () => {
      const id = await saveRegDraft(token, productId, draft, createKey.current);
      if (id) setProductId(id);
      setIndex(result.next);
    });
  };

  const submit = () => run(async () => {
    const id = await submitRegistration(token, productId, draft, createKey.current);
    setProductId(id);
    setDone(true);
  });

  if (done) return <RegistrationDone />;

  return (
    <View style={{ gap: space.lg }}>
      <RegistrationProgress steps={REG_STEPS} current={index} onJump={setIndex} />
      <current.Component draft={draft} set={set} productId={productId} />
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
