import { Button, Chip, Failed, Field, GlassCard, ListSkeleton, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useCallback, useState } from "react";
import { StyleSheet, View } from "react-native";
import { getSellerStore, saveSellerStore, type SellerStore, type SellerStoreDraft } from "../../../api/sellerStore";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { SHIP_BY_CHOICES, digitsToNumber, toDraft, toSaveBody, validateStoreDraft, type StoreError } from "../../store/logic";

/** S-05 store settings as section cards. Staff, payout account and delisting link out to their own screens. */
export default function StoreScreen() {
  const { t } = useT();
  const { token } = useSession();
  const fetcher = useCallback((tok: string) => getSellerStore(tok), []);
  const { state, reload } = useAsyncData(fetcher, token);
  if (state.status === "loading") return <Screen><ListSkeleton rows={4} /></Screen>;
  if (state.status === "error") {
    return <Screen><Failed text={t("sellerStore.loadError")} retryLabel={t("sellerStaff.retry")} onRetry={reload} /></Screen>;
  }
  return <StoreForm saved={state.data} />;
}

/** Form state starts from the saved store; the draft is only sent on save. */
function StoreForm({ saved }: { saved: SellerStore | null | undefined }) {
  const { t } = useT();
  const { token } = useSession();
  const [draft, setDraft] = useState<SellerStoreDraft>(() => toDraft(saved));
  const [introEn, setIntroEn] = useState(saved?.introEn ?? "");
  const [errors, setErrors] = useState<StoreError[]>([]);
  const [status, setStatus] = useState<"idle" | "busy" | "saved" | "failed">("idle");
  const set = <K extends keyof SellerStoreDraft>(k: K, v: SellerStoreDraft[K]) => setDraft((d) => ({ ...d, [k]: v }));

  const save = async () => {
    const problems = validateStoreDraft(draft);
    setErrors(problems);
    if (problems.length > 0 || !token) return;
    setStatus("busy");
    try {
      const next = await saveSellerStore(token, toSaveBody(draft));
      setIntroEn(next.introEn);
      setStatus("saved");
    } catch {
      setStatus("failed");
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("sellerStore.title")}</Txt>
      <GlassCard strong>
        <Field label={t("sellerStore.intro")} value={draft.introKo} multiline onChangeText={(v) => set("introKo", v)} />
        <Txt variant="caption" dim>{t("sellerStore.introEn")}</Txt>
        <Txt variant="caption">{introEn || t("sellerStore.introUnavailable")}</Txt>
      </GlassCard>
      <GlassCard strong>
        <Field label={t("sellerStore.shippingFee")} value={String(draft.shippingFeeKrw)} keyboardType="number-pad"
          onChangeText={(v) => set("shippingFeeKrw", digitsToNumber(v))} />
        <Field label={t("sellerStore.freeShippingMin")} value={draft.freeShippingMinKrw === null ? "" : String(draft.freeShippingMinKrw)}
          keyboardType="number-pad"
          onChangeText={(v) => set("freeShippingMinKrw", v.trim() === "" ? null : digitsToNumber(v))} />
        <Txt variant="caption" dim>{t("sellerStore.shipBy")}</Txt>
        <View style={styles.row}>
          {SHIP_BY_CHOICES.map((n) => (
            <Chip key={n} label={String(n)} selected={draft.shipByBusinessDays === n} onPress={() => set("shipByBusinessDays", n)} />
          ))}
        </View>
        <Txt variant="caption" dim>{t("sellerStore.shipByDefault")}</Txt>
      </GlassCard>
      <GlassCard strong>
        <Field label={t("sellerStore.returnAddress")} value={draft.returnAddress} multiline onChangeText={(v) => set("returnAddress", v)} />
        <Field label={t("sellerStore.returnFee")} value={String(draft.returnFeeKrw)} keyboardType="number-pad"
          onChangeText={(v) => set("returnFeeKrw", digitsToNumber(v))} />
      </GlassCard>
      <GlassCard strong>
        <Field label={t("sellerStore.alimtalkPhone")} value={draft.alimtalkPhone} keyboardType="phone-pad"
          onChangeText={(v) => set("alimtalkPhone", v)} />
      </GlassCard>
      <GlassCard>
        <View style={styles.row}>
          <Button kind="glass" label={t("sellerStore.links.staff")} onPress={() => router.push("/(seller)/staff")} />
          <Button kind="glass" label={t("sellerStore.links.payout")} onPress={() => router.push("/(seller)/money/payout-account")} />
          <Button kind="glass" label={t("sellerStore.links.withdraw")} onPress={() => router.push("/(seller)/withdraw")} />
        </View>
      </GlassCard>
      {errors.map((e) => <Txt key={e} variant="caption" tone={color.danger}>{t(`sellerStore.errors.${e}`)}</Txt>)}
      {status === "failed" ? <Txt variant="caption" tone={color.danger}>{t("sellerStore.errors.saveFailed")}</Txt> : null}
      {status === "saved" ? <Txt variant="caption" dim>{t("sellerStore.saved")}</Txt> : null}
      <Button label={t("sellerStore.save")} onPress={save} busy={status === "busy"} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
