import { useState, type FormEvent } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { Field, TextInput } from "../ui/Field";
import { Panel } from "../ui/Panel";
import { putStore, type StoreSettingsDraft, type StoreSettingsView } from "./storeApi";
import { DISPATCH_DAY_OPTIONS, validateStoreDraft, type StoreErrors } from "./storeRules";

interface FormState {
  readonly introKo: string;
  readonly shippingFee: string;
  readonly freeShippingMin: string;
  readonly returnAddress: string;
  readonly returnFee: string;
  readonly alimtalkPhone: string;
  readonly dispatchDays: string;
}

const fromView = (v: StoreSettingsView): FormState => ({
  introKo: v.introKo,
  shippingFee: String(v.shippingFeeKrw),
  freeShippingMin: v.freeShippingMinKrw === null ? "" : String(v.freeShippingMinKrw),
  returnAddress: v.returnAddress,
  returnFee: String(v.returnFeeKrw),
  alimtalkPhone: v.alimtalkPhone,
  dispatchDays: String(v.dispatchDeadlineDays),
});

/** Empty number inputs mean zero (fees) or no threshold (free shipping). */
const toDraft = (f: FormState): StoreSettingsDraft => ({
  introKo: f.introKo,
  shippingFeeKrw: Number(f.shippingFee || 0),
  freeShippingMinKrw: f.freeShippingMin === "" ? null : Number(f.freeShippingMin),
  returnAddress: f.returnAddress,
  returnFeeKrw: Number(f.returnFee || 0),
  alimtalkPhone: f.alimtalkPhone,
  dispatchDeadlineDays: Number(f.dispatchDays),
});

/** Seeded once from the loaded settings; later saves keep the user's draft and only update the cache. */
export function StoreForm({ initial }: { readonly initial: StoreSettingsView }) {
  const { t } = useT();
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const [form, setForm] = useState<FormState>(() => fromView(initial));
  const [saved, setSaved] = useState(false);
  const errors: StoreErrors = validateStoreDraft(toDraft(form));
  const hasErrors = Object.keys(errors).length > 0;

  const save = useMutation({
    mutationFn: () => putStore(session!, toDraft(form)),
    onSuccess: (next) => {
      setSaved(true);
      queryClient.setQueryData(["seller", "store", session?.me.id], next);
    },
  });

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    if (hasErrors) return;
    setSaved(false);
    save.mutate();
  };

  const set = (key: keyof FormState) => (event: { target: { value: string } }) => {
    setSaved(false);
    setForm((prev) => ({ ...prev, [key]: event.target.value }));
  };

  const msg = (field: keyof StoreErrors) => {
    const code = errors[field];
    return code === undefined ? undefined : t(`store.err.${code}`);
  };

  return (
    <form onSubmit={onSubmit} noValidate>
      <Panel title={t("store.introTitle")}>
        <Field label={t("store.introLabel")} error={msg("introKo")} hint={t("store.introHint")}>
          <textarea
            value={form.introKo}
            onChange={set("introKo")}
            rows={4}
            aria-invalid={errors.introKo !== undefined}
            className="w-full rounded-[10px] border border-[#dddddd] bg-canvas p-3 text-sm"
          />
        </Field>
      </Panel>

      <Panel title={t("store.shippingTitle")}>
        <div className="grid grid-cols-[repeat(auto-fit,minmax(220px,1fr))] gap-x-4">
          <Field label={t("store.shippingFee")} error={msg("shippingFeeKrw")}>
            <TextInput inputMode="numeric" value={form.shippingFee} onChange={set("shippingFee")} invalid={errors.shippingFeeKrw !== undefined} />
          </Field>
          <Field label={t("store.freeShippingMin")} error={msg("freeShippingMinKrw")} hint={t("store.freeShippingHint")}>
            <TextInput inputMode="numeric" value={form.freeShippingMin} onChange={set("freeShippingMin")} invalid={errors.freeShippingMinKrw !== undefined} />
          </Field>
          <Field label={t("store.dispatchDays")} error={msg("dispatchDeadlineDays")} hint={t("store.dispatchHint")}>
            <select
              value={form.dispatchDays}
              onChange={set("dispatchDays")}
              className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm"
            >
              {DISPATCH_DAY_OPTIONS.map((d) => (
                <option key={d} value={String(d)}>
                  {t(d === 2 ? "store.dispatchDefault" : "store.dispatchOption", { days: d })}
                </option>
              ))}
            </select>
          </Field>
          <Field label={t("store.returnFee")} error={msg("returnFeeKrw")}>
            <TextInput inputMode="numeric" value={form.returnFee} onChange={set("returnFee")} invalid={errors.returnFeeKrw !== undefined} />
          </Field>
        </div>
        <Field label={t("store.returnAddress")} error={msg("returnAddress")}>
          <TextInput value={form.returnAddress} onChange={set("returnAddress")} invalid={errors.returnAddress !== undefined} />
        </Field>
      </Panel>

      <Panel title={t("store.alimtalkTitle")}>
        <Field label={t("store.alimtalkPhone")} error={msg("alimtalkPhone")} hint={t("store.alimtalkHint")}>
          <TextInput inputMode="tel" value={form.alimtalkPhone} onChange={set("alimtalkPhone")} invalid={errors.alimtalkPhone !== undefined} />
        </Field>
      </Panel>

      {save.isError && (
        <p role="alert" className="mb-3 text-sm text-red-600">
          {t("store.saveError")}
        </p>
      )}
      <div className="flex items-center gap-3">
        <Button type="submit" disabled={hasErrors || save.isPending}>
          {t("store.save")}
        </Button>
        {saved && <span className="text-sm text-[#12B76A]">{t("store.saved")}</span>}
      </div>
    </form>
  );
}
