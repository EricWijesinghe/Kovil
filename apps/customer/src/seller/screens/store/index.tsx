import { Button, Chip, Failed, Field, GlassCard, ListSkeleton, Screen, Txt, color, space } from "@kovil/ui";
import { useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { getStoreSettings, updateStoreSettings, type StoreSettings } from "../../../api/sellerStore";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { DISPATCH_DAY_OPTIONS, introForDisplay, runSaveStore, toForm, type StoreForm } from "../../store/logic";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { useAsyncData } from "../../money/useAsyncData";

/** S-05 store settings: one card per section (prototype s-store). Saves the whole form at once. */
export default function StoreScreen() {
  const { t } = useT();
  const { token } = useSession();
  const router = useRouter();
  const { state, reload } = useAsyncData(getStoreSettings, token);
  const [form, setForm] = useState<StoreForm | null>(null);
  const [errorKeys, setErrorKeys] = useState<string[]>([]);
  const [saved, setSaved] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (state.status === "ready") setForm(toForm(state.data));
  }, [state]);

  const set = <K extends keyof StoreForm>(key: K, value: StoreForm[K]) => {
    setSaved(false);
    setForm((f) => (f ? { ...f, [key]: value } : f));
  };

  const save = async () => {
    if (!token || !form) return;
    setBusy(true);
    const result = await runSaveStore({ update: (draft) => updateStoreSettings(token, draft) }, form);
    setBusy(false);
    if (result.ok) {
      setErrorKeys([]);
      setSaved(true);
      setForm(toForm(result.value));
    } else setErrorKeys([result.errorKey]);
  };

  return (
    <Screen>
      <Txt variant="title">{t("sellerStore.title")}</Txt>
      {state.status === "loading" ? <ListSkeleton rows={4} /> : null}
      {state.status === "error" ? <Failed text={t("sellerStore.loadFailed")} retryLabel={t("sellerStore.retry")} onRetry={reload} /> : null}
      {state.status === "ready" && form ? (
        <SellerFadeIn>
          <IntroCard form={form} set={set} data={state.data} />
          <GlassCard strong>
            <Txt variant="bodyLg">{t("sellerStore.shipping.title")}</Txt>
            <Field label={t("sellerStore.shipping.fee")} value={form.shippingFee} keyboardType="number-pad" onChangeText={(v) => set("shippingFee", v)} />
            <Field label={t("sellerStore.shipping.threshold")} value={form.freeShippingMin} keyboardType="number-pad" onChangeText={(v) => set("freeShippingMin", v)} />
            <Txt variant="caption" dim>{t("sellerStore.shipping.thresholdHint")}</Txt>
          </GlassCard>
          <GlassCard strong>
            <Txt variant="bodyLg">{t("sellerStore.returns.title")}</Txt>
            <Field label={t("sellerStore.returns.address")} value={form.returnAddress} multiline onChangeText={(v) => set("returnAddress", v)} />
            <Field label={t("sellerStore.returns.fee")} value={form.returnFee} keyboardType="number-pad" onChangeText={(v) => set("returnFee", v)} />
          </GlassCard>
          <GlassCard strong>
            <Txt variant="bodyLg">{t("sellerStore.dispatch.title")}</Txt>
            <View style={styles.row}>
              {DISPATCH_DAY_OPTIONS.map((days) => (
                <Chip key={days} label={t("sellerStore.dispatch.days", { days })} selected={form.dispatchDays === days} onPress={() => set("dispatchDays", days)} />
              ))}
            </View>
            <Txt variant="caption" dim>{t("sellerStore.dispatch.hint")}</Txt>
          </GlassCard>
          <GlassCard strong>
            <Txt variant="bodyLg">{t("sellerStore.alimtalk.title")}</Txt>
            <Field label={t("sellerStore.alimtalk.phone")} value={form.alimtalkPhone} keyboardType="phone-pad" onChangeText={(v) => set("alimtalkPhone", v)} />
            <Txt variant="caption" dim>{t("sellerStore.alimtalk.hint")}</Txt>
          </GlassCard>
          <GlassCard strong>
            <Txt variant="bodyLg">{t("sellerStore.settlement.title")}</Txt>
            <Txt variant="caption" dim>{t("sellerStore.settlement.hint")}</Txt>
            <Button kind="glass" label={t("sellerStore.settlement.open")} onPress={() => router.push("/(seller)/money/payout-account")} />
          </GlassCard>
          {errorKeys.map((key) => (
            <Txt key={key} variant="caption" tone={color.danger}>{t(key)}</Txt>
          ))}
          {saved ? <Txt variant="caption">{t("sellerStore.saved")}</Txt> : null}
          <Button label={t("sellerStore.save")} onPress={save} busy={busy} />
        </SellerFadeIn>
      ) : null}
    </Screen>
  );
}

/** Introduction card: Korean input plus the English copy the buyer sees. */
function IntroCard({ form, set, data }: { form: StoreForm; set: <K extends keyof StoreForm>(key: K, value: StoreForm[K]) => void; data: StoreSettings }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt variant="bodyLg">{t("sellerStore.intro.title")}</Txt>
      <Field label={t("sellerStore.intro.label")} value={form.introKo} multiline onChangeText={(v) => set("introKo", v)} />
      <Txt variant="caption" dim>{t("sellerStore.intro.preview")}</Txt>
      <Txt variant="caption">{introForDisplay(data) || t("sellerStore.intro.empty")}</Txt>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
