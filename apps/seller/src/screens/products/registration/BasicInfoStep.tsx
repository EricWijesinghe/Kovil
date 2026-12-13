import { useQuery } from "@tanstack/react-query";
import { useNavigate } from "@tanstack/react-router";
import { useState, type ChangeEvent } from "react";
import { useAuth } from "../../../auth";
import { listCategoryTree } from "../../../registration/registrationApi";
import { useRegistration } from "../../../registration/RegistrationContext";
import { basicProblem, leafCategories, REG_BRAND_MAX, REG_TITLE_MAX, type RegBasic } from "../../../registration/registrationRules";
import { shippingProblem, type RegShipping } from "../../../registration/shippingRules";
import { useT } from "../../../i18n";
import { Button } from "../../../ui/Button";
import { Field, TextInput } from "../../../ui/Field";
import { Panel } from "../../../ui/Panel";
import { RegFooter, RegPage } from "./RegistrationLayout";
import { ShippingFields } from "./ShippingFields";

/**
 * Prototype s-reg-1: Korean-only basic info (category, name, 판매가, brand, description). Title, category and
 * price are required; the server translates on save. 발송 기한 and 배송비 default to the store settings.
 */
export function BasicInfoStep() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const { draft, update: updateDraft } = useRegistration();
  const [form, setForm] = useState<RegBasic>(draft.basic);
  const [shipping, setShipping] = useState<RegShipping>(draft.shipping);
  const [attempted, setAttempted] = useState(false);

  const categories = useQuery({
    queryKey: ["seller", "categories", "ko"],
    queryFn: () => listCategoryTree(session!, "ko"),
    enabled: session !== null,
  });
  const options = leafCategories(categories.data ?? []);

  const set = (patch: Partial<RegBasic>) => setForm((f) => ({ ...f, ...patch }));
  const onCategory = (e: ChangeEvent<HTMLSelectElement>) => {
    const picked = options.find((o) => o.id === e.target.value);
    set({ categoryId: picked?.id ?? "", categorySlug: picked?.slug ?? "", categoryPath: picked?.label ?? "" });
  };

  const problem = basicProblem(form);
  const titleError = attempted && (problem === "title" || problem === "titleTooLong") ? t(`registration.basic.problem.${problem}`) : undefined;
  const categoryError = attempted && problem === "category" ? t("registration.basic.problem.category") : undefined;
  const priceError = attempted && problem === "price" ? t("registration.basic.problem.price") : undefined;
  const shipProblem = shippingProblem(shipping);

  const next = () => {
    setAttempted(true);
    if (problem !== null || shipProblem !== null) return;
    updateDraft({ basic: form, shipping });
    void navigate({ to: "/products/new/2" });
  };

  return (
    <RegPage step={0}>
      <Panel>
        <Field label={`${t("registration.basic.categoryLabel")} *`} error={categoryError}>
          {categories.isError ? (
            <div role="alert" className="flex items-center gap-3 text-sm text-red-600">
              {t("registration.categoryError")}
              <Button variant="outline" size="sm" onClick={() => void categories.refetch()}>
                {t("common.retry")}
              </Button>
            </div>
          ) : (
            <select
              className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm"
              value={form.categoryId}
              disabled={categories.isPending}
              onChange={onCategory}
            >
              <option value="">{categories.isPending ? t("common.loading") : t("registration.basic.categoryPlaceholder")}</option>
              {options.map((o) => (
                <option key={o.id} value={o.id}>
                  {o.label}
                </option>
              ))}
            </select>
          )}
        </Field>
        <Field label={`${t("registration.basic.titleLabel")} *`} error={titleError} hint={t("registration.basic.titleHelp")}>
          <TextInput
            value={form.title}
            maxLength={REG_TITLE_MAX}
            placeholder={t("registration.basic.titlePlaceholder")}
            invalid={titleError !== undefined}
            onChange={(e) => set({ title: e.target.value })}
          />
        </Field>
        <Field label={`${t("registration.basic.priceLabel")} *`} error={priceError}>
          <TextInput inputMode="numeric" value={form.priceKrw} invalid={priceError !== undefined} onChange={(e) => set({ priceKrw: e.target.value })} />
        </Field>
        <Field label={t("registration.basic.brandLabel")}>
          <TextInput value={form.brand} maxLength={REG_BRAND_MAX} onChange={(e) => set({ brand: e.target.value })} />
        </Field>
        <Field label={t("registration.basic.descriptionLabel")} error={attempted && problem === "descriptionTooLong" ? t("registration.basic.problem.descriptionTooLong") : undefined}>
          <textarea
            className="min-h-[120px] w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 py-2 text-sm"
            value={form.description}
            onChange={(e) => set({ description: e.target.value })}
          />
        </Field>
      </Panel>
      <ShippingFields value={shipping} onChange={setShipping} feeError={attempted && shipProblem !== null} />
      <RegFooter onNext={next} saveDraft={() => ({ ...draft, basic: form, shipping })} />
    </RegPage>
  );
}
