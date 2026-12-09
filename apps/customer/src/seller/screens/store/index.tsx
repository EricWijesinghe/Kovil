import { Button, Chip, Failed, Field, GlassCard, Loading, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useCallback, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { getStoreSettings, putStoreSettings, type StoreSettings } from "../../store/storeApi";
import { draftFromForm, formFromSettings, SHIP_BY_OPTIONS, storeFormErrors, type StoreForm } from "../../store/storeForm";

/** Store settings (S-05, prototype s-store): one card per section, one save for the whole form. */
export default function StoreSettingsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const fetcher = useCallback((tok: string) => getStoreSettings(tok), []);
  const { state, reload } = useAsyncData(fetcher, token);

  return (
    <Screen>
      <Txt variant="title">{t("sellerStore.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? <StoreEditor settings={state.data} token={token} /> : null}
    </Screen>
  );
}

function StoreEditor({ settings, token }: { settings: StoreSettings; token: string | undefined }) {
  const { t } = useT();
  const [form, setForm] = useState<StoreForm>(() => formFromSettings(settings));
  const [errors, setErrors] = useState<string[]>([]);
  const [saved, setSaved] = useState(false);
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);

  const patch = (next: Partial<StoreForm>) => {
    setForm((f) => ({ ...f, ...next }));
    setSaved(false);
  };

  const save = async () => {
    const found = storeFormErrors(form);
    setErrors(found);
    if (found.length > 0) return;
    setBusy(true);
    setFailed(false);
    try {
      await putStoreSettings(token, draftFromForm(form));
      setSaved(true);
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={styles.stack}>
      <GlassCard strong>
        <Txt variant="title">{t("sellerStore.intro.title")}</Txt>
        <Field label={t("sellerStore.intro.ko")} value={form.introKo} multiline onChangeText={(v) => patch({ introKo: v })} />
        <View style={styles.block}>
          <Txt variant="caption" dim>{t("sellerStore.intro.enPreview")}</Txt>
          <Txt>{settings.introEn || t("sellerStore.intro.noTranslation")}</Txt>
        </View>
      </GlassCard>

      <GlassCard strong>
        <Txt variant="title">{t("sellerStore.shipping.title")}</Txt>
        <Field label={t("sellerStore.shipping.fee")} value={form.shippingFee} keyboardType="number-pad"
          onChangeText={(v) => patch({ shippingFee: v })} />
        <Chip label={t("sellerStore.shipping.freeOn")} selected={form.freeShippingOn}
          onPress={() => patch({ freeShippingOn: !form.freeShippingOn })} />
        {form.freeShippingOn ? (
          <Field label={t("sellerStore.shipping.freeMin")} value={form.freeShippingMin} keyboardType="number-pad"
            onChangeText={(v) => patch({ freeShippingMin: v })} />
        ) : null}
        <Txt variant="caption" dim>{t("sellerStore.shipping.shipBy")}</Txt>
        <View style={styles.chips}>
          {SHIP_BY_OPTIONS.map((days) => (
            <Chip key={days} label={t("sellerStore.shipping.days", { n: days })} selected={form.shipByDays === days}
              onPress={() => patch({ shipByDays: days })} />
          ))}
        </View>
      </GlassCard>

      <GlassCard strong>
        <Txt variant="title">{t("sellerStore.returns.title")}</Txt>
        <Field label={t("sellerStore.returns.address")} value={form.returnAddress} multiline
          onChangeText={(v) => patch({ returnAddress: v })} />
        <Field label={t("sellerStore.returns.fee")} value={form.returnFee} keyboardType="number-pad"
          onChangeText={(v) => patch({ returnFee: v })} />
      </GlassCard>

      <GlassCard strong>
        <Txt variant="title">{t("sellerStore.alimtalk.title")}</Txt>
        <Field label={t("sellerStore.alimtalk.phone")} value={form.alimtalkPhone} keyboardType="phone-pad"
          onChangeText={(v) => patch({ alimtalkPhone: v })} />
      </GlassCard>

      <GlassCard strong>
        <Txt variant="title">{t("sellerStore.settlement.title")}</Txt>
        <Txt variant="caption" dim>{t("sellerStore.settlement.body")}</Txt>
        <Button label={t("sellerStore.settlement.open")} kind="glass"
          onPress={() => router.navigate("/(seller)/money/payout-account")} />
      </GlassCard>

      {errors.map((e) => (
        <Txt key={e} variant="caption" tone={color.danger}>{t(`sellerStore.errors.${e}`)}</Txt>
      ))}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("sellerStore.errors.saveFailed")}</Txt> : null}
      {saved ? <Txt variant="caption">{t("sellerStore.saved")}</Txt> : null}
      <View style={styles.actions}>
        <Button label={t("sellerStore.save")} onPress={save} busy={busy} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: space.lg },
  block: { gap: space.xs },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  actions: { flexDirection: "row", justifyContent: "flex-end" },
});
