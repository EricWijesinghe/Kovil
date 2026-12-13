import { SHIP_DUE_CHOICES, SHIPPING_MODES, type RegShipping, type ShippingMode } from "../../../registration/shippingRules";
import { useT } from "../../../i18n";
import { Field, TextInput } from "../../../ui/Field";
import { Panel } from "../../../ui/Panel";

const SELECT = "h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm";

/** Step 1 발송 기한 and 배송비 for this product; blank choices keep the store defaults. */
export function ShippingFields({
  value,
  onChange,
  feeError,
}: {
  readonly value: RegShipping;
  readonly onChange: (next: RegShipping) => void;
  readonly feeError: boolean;
}) {
  const { t } = useT();
  const set = (patch: Partial<RegShipping>) => onChange({ ...value, ...patch });
  return (
    <Panel title={t("registration.basic.shipping.title")}>
      <Field label={t("registration.basic.shipping.dueLabel")} hint={t("registration.basic.shipping.dueHint")}>
        <select className={SELECT} value={value.shipDueDays} onChange={(e) => set({ shipDueDays: e.target.value })}>
          {SHIP_DUE_CHOICES.map((days) => (
            <option key={days} value={days}>
              {days === "" ? t("registration.basic.shipping.storeDefault") : t("registration.basic.shipping.dueDays", { days })}
            </option>
          ))}
        </select>
      </Field>
      <Field label={t("registration.basic.shipping.feeLabel")}>
        <select className={SELECT} value={value.shippingMode} onChange={(e) => set({ shippingMode: e.target.value as ShippingMode })}>
          {SHIPPING_MODES.map((mode) => (
            <option key={mode} value={mode}>
              {t(`registration.basic.shipping.mode.${mode}`)}
            </option>
          ))}
        </select>
      </Field>
      {value.shippingMode === "custom" && (
        <Field label={t("registration.basic.shipping.feeAmount")} error={feeError ? t("registration.basic.shipping.feeProblem") : undefined}>
          <TextInput inputMode="numeric" value={value.shippingFeeKrw} invalid={feeError} onChange={(e) => set({ shippingFeeKrw: e.target.value })} />
        </Field>
      )}
    </Panel>
  );
}
