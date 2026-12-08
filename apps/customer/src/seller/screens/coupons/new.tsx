import { Button, Chip, color, Field, formatKrw, GlassCard, Screen, Txt } from "@kovil/ui";
import { SellerBottomActions } from "../../SellerBottomActions";
import { useState } from "react";
import { createSellerCoupon, type SellerCouponIssuance } from "../../../api/sellerCoupons";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { buildCreateRequest, ISSUANCE_METHODS, parseKrw, type CouponFormError, type CouponFormInput } from "../../coupons/logic";

const INITIAL: CouponFormInput = {
  name: "",
  kind: "FIXED",
  amount: "",
  percent: "",
  maxDiscount: "",
  minSpend: "",
  startsOn: "",
  endsOn: "",
  quantity: "",
  issuance: "CODE",
};

/** Create a seller coupon: section cards (discount, minimum order, period, quantity, issuance). */
export default function SellerCouponNew() {
  const { t } = useT();
  const { token } = useSession();
  const [form, setForm] = useState<CouponFormInput>(INITIAL);
  const [formError, setFormError] = useState<CouponFormError | null>(null);
  const [saveError, setSaveError] = useState<string | null>(null);
  const [code, setCode] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const set = (patch: Partial<CouponFormInput>) => setForm((f) => ({ ...f, ...patch }));
  const errorText = (key: CouponFormError | null, field: CouponFormError) =>
    key === field ? t(`sellerCoupons.error.${field}`) : undefined;
  const isPercent = form.kind === "PERCENT";
  const previewAmount = parseKrw(form.amount);

  const save = async () => {
    const built = buildCreateRequest(form);
    if (!built.ok) {
      setFormError(built.error);
      return;
    }
    setFormError(null);
    setSaveError(null);
    setBusy(true);
    try {
      const created = await createSellerCoupon(token, built.body);
      setCode(created.code);
    } catch {
      setSaveError(t("sellerCoupons.saveFailed"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("sellerCoupons.form.title")}</Txt>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerCoupons.form.discountType")}</Txt>
        <Chip label={t("sellerCoupons.kind.FIXED")} selected={form.kind === "FIXED"} onPress={() => set({ kind: "FIXED" })} />
        <Chip label={t("sellerCoupons.kind.PERCENT")} selected={isPercent} onPress={() => set({ kind: "PERCENT" })} />
        <Field label={t("sellerCoupons.form.name")} value={form.name} onChangeText={(name) => set({ name })} error={errorText(formError, "name")} />
        {isPercent ? (
          <Field label={t("sellerCoupons.form.percent")} value={form.percent} onChangeText={(percent) => set({ percent })} keyboardType="number-pad" error={errorText(formError, "percent")} />
        ) : (
          <Field label={t("sellerCoupons.form.amount")} value={form.amount} onChangeText={(amount) => set({ amount })} keyboardType="number-pad" error={errorText(formError, "amount")} />
        )}
        {isPercent ? (
          <Field label={t("sellerCoupons.form.maxDiscount")} value={form.maxDiscount} onChangeText={(maxDiscount) => set({ maxDiscount })} keyboardType="number-pad" error={errorText(formError, "maxDiscount")} />
        ) : null}
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerCoupons.form.minSpend")}</Txt>
        <Field label={t("sellerCoupons.form.minSpend")} value={form.minSpend} onChangeText={(minSpend) => set({ minSpend })} keyboardType="number-pad" />
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerCoupons.form.period")}</Txt>
        <Field label={t("sellerCoupons.form.startsOn")} value={form.startsOn} onChangeText={(startsOn) => set({ startsOn })} placeholder="2026-12-10" error={errorText(formError, "period")} />
        <Field label={t("sellerCoupons.form.endsOn")} value={form.endsOn} onChangeText={(endsOn) => set({ endsOn })} placeholder="2026-12-20" />
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerCoupons.form.quantity")}</Txt>
        <Field label={t("sellerCoupons.form.quantity")} value={form.quantity} onChangeText={(quantity) => set({ quantity })} keyboardType="number-pad" error={errorText(formError, "quantity")} />
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerCoupons.form.issuance")}</Txt>
        {ISSUANCE_METHODS.map((method: SellerCouponIssuance) => (
          <Chip key={method} label={t(`sellerCoupons.issuance.${method}`)} selected={form.issuance === method} onPress={() => set({ issuance: method })} />
        ))}
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerCoupons.form.preview")}</Txt>
        <Txt variant="caption" dim>{t("sellerCoupons.form.previewNote")}</Txt>
        <Txt>{form.name.trim() || "—"}</Txt>
        {previewAmount > 0 && !isPercent ? <Txt variant="bodyLg">{`${formatKrw(previewAmount)} off`}</Txt> : null}
      </GlassCard>
      {saveError ? <Txt variant="caption" tone={color.danger}>{saveError}</Txt> : null}
      {code ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("sellerCoupons.form.codeOnce")}</Txt>
          <Txt variant="bodyLg">{code}</Txt>
        </GlassCard>
      ) : (
        <SellerBottomActions><Button label={t("sellerCoupons.form.save")} kind="primary" busy={busy} disabled={busy} onPress={save} /></SellerBottomActions>
      )}
    </Screen>
  );
}
