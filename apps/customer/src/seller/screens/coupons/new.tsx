import { Button, Chip, color, Field, formatKrw, GlassCard, Screen, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { createSellerCoupon, type SellerIssuanceMethod } from "../../../api/sellerCoupons";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import {
  discountForOrderKrw,
  ISSUANCE_METHODS,
  PREVIEW_ORDER_KRW,
  type SellerCouponForm,
  toCreateRequest,
  validateSellerCoupon,
} from "./couponRules";

const EMPTY: SellerCouponForm = {
  name: "", kind: "FIXED", amount: "", maxDiscount: "", minOrder: "", startsAt: "", endsAt: "",
  quantity: "", productIds: "", issuance: null,
};

/** Create a seller coupon: section cards on the left, a fixed consumer preview on the right (S2-11 create). */
export default function SellerCouponNewScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [form, setForm] = useState<SellerCouponForm>(EMPTY);
  const [errors, setErrors] = useState<string[]>([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const patch = (change: Partial<SellerCouponForm>) => setForm((prev) => ({ ...prev, ...change }));

  const save = async () => {
    const problems = validateSellerCoupon(form, new Date());
    setErrors(problems);
    if (problems.length > 0) return;
    setBusy(true);
    setFailed(false);
    try {
      await createSellerCoupon(token, toCreateRequest(form));
      router.back();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const err = (key: string) => (errors.includes(key) ? t("sellerCoupons.error." + key) : undefined);
  const percent = form.kind === "PERCENT";
  const discountKrw = discountForOrderKrw(form, PREVIEW_ORDER_KRW);

  return (
    <Screen>
      <Txt variant="title">{t("sellerCoupons.createTitle")}</Txt>
      <View style={styles.layout}>
        <View style={styles.form}>
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerCoupons.section.basic")}</Txt>
            <Field label={t("sellerCoupons.name")} value={form.name} onChangeText={(v) => patch({ name: v })} error={err("name")} />
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerCoupons.section.discount")}</Txt>
            <View style={styles.chips}>
              <Chip label={t("sellerCoupons.kind.FIXED")} selected={!percent} onPress={() => patch({ kind: "FIXED" })} />
              <Chip label={t("sellerCoupons.kind.PERCENT")} selected={percent} onPress={() => patch({ kind: "PERCENT" })} />
            </View>
            <Field
              label={percent ? t("sellerCoupons.percent") : t("sellerCoupons.amount")}
              value={form.amount}
              onChangeText={(v) => patch({ amount: v })}
              keyboardType="number-pad"
              error={err("amount")}
            />
            {percent ? (
              <Field label={t("sellerCoupons.maxDiscount")} value={form.maxDiscount} onChangeText={(v) => patch({ maxDiscount: v })} keyboardType="number-pad" error={err("maxDiscount")} />
            ) : null}
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerCoupons.section.conditions")}</Txt>
            <Field label={t("sellerCoupons.minOrder")} value={form.minOrder} onChangeText={(v) => patch({ minOrder: v })} keyboardType="number-pad" error={err("minOrder")} />
            <Field label={t("sellerCoupons.startsAt")} value={form.startsAt} onChangeText={(v) => patch({ startsAt: v })} placeholder="2026-12-09T00:00:00Z" error={err("period")} />
            <Field label={t("sellerCoupons.endsAt")} value={form.endsAt} onChangeText={(v) => patch({ endsAt: v })} placeholder="2026-12-31T23:59:00Z" />
            <Field label={t("sellerCoupons.quantity")} value={form.quantity} onChangeText={(v) => patch({ quantity: v })} keyboardType="number-pad" error={err("quantity")} />
            <Field label={t("sellerCoupons.productIds")} value={form.productIds} onChangeText={(v) => patch({ productIds: v })} error={err("productIds")} />
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("sellerCoupons.section.issuance")}</Txt>
            <View style={styles.chips}>
              {ISSUANCE_METHODS.map((m: SellerIssuanceMethod) => (
                <Chip key={m} label={t(`sellerCoupons.issuance.${m}`)} selected={form.issuance === m} onPress={() => patch({ issuance: m })} />
              ))}
            </View>
            {err("issuance") ? <Txt variant="caption" tone={color.danger}>{err("issuance")}</Txt> : null}
          </GlassCard>
          {failed ? <Txt variant="caption" tone={color.danger}>{t("sellerCoupons.saveFailed")}</Txt> : null}
          <Button label={t("sellerCoupons.save")} kind="primary" busy={busy} disabled={busy} onPress={save} />
        </View>
        <View style={styles.preview}>
          <GlassCard>
            <Txt variant="caption" dim>{t("sellerCoupons.preview")}</Txt>
            <Txt variant="bodyLg">{form.name || t("sellerCoupons.previewName")}</Txt>
            <Txt variant="title">
              {percent ? t("sellerCoupons.percentOff", { percent: form.amount || 0 }) : formatKrw(Number(form.amount) || 0)}
            </Txt>
            <Txt variant="caption" dim>
              {form.minOrder ? t("sellerCoupons.minOrderNote", { amount: formatKrw(Number(form.minOrder)) }) : t("sellerCoupons.noMinOrder")}
            </Txt>
            {percent && form.maxDiscount ? <Txt variant="caption" dim>{t("sellerCoupons.maxNote", { amount: formatKrw(Number(form.maxDiscount)) })}</Txt> : null}
            <Txt variant="caption" dim>{t("sellerCoupons.previewSample", { amount: formatKrw(PREVIEW_ORDER_KRW), discount: formatKrw(discountKrw) })}</Txt>
          </GlassCard>
        </View>
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  layout: { flexDirection: "row", flexWrap: "wrap", gap: space.lg, alignItems: "flex-start" },
  form: { flexGrow: 2, flexBasis: 360, gap: space.md },
  preview: { flexGrow: 1, flexBasis: 260 },
  chips: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
