import { useState, type FormEvent } from "react";
import { Navigate, useNavigate } from "@tanstack/react-router";
import { useMutation, useQuery } from "@tanstack/react-query";
import { SellerApiError } from "../api";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { Field, TextInput } from "../ui/Field";
import { Panel } from "../ui/Panel";
import { Logo } from "../ui/Logo";
import { getMyApplication, submitApplication, type ApplicationForm } from "./applicationApi";
import { validateApplicationDraft, type ApplicationErrors } from "./applicationRules";

const EMPTY: ApplicationForm = {
  businessType: "",
  displayName: "",
  regNo: "",
  salesRegNo: "",
  representative: "",
  contact: "",
  road: "",
  detail: "",
  postalCode: "",
};

/** 입점 신청서. Reachable without a seller session; the server accepts any signed-in account. */
export function ApplyScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState<ApplicationForm>(EMPTY);
  const [touched, setTouched] = useState(false);
  const existing = useQuery({
    queryKey: ["seller", "application", session?.me.id],
    queryFn: () => getMyApplication(session!),
    enabled: session !== null,
  });
  const submit = useMutation({
    mutationFn: () => submitApplication(session!, form),
    onSuccess: () => void navigate({ to: "/apply/status" }),
  });

  if (session === null) return <Navigate to="/login" />;
  // Only a rejected application (or none) can be re-submitted; anything else belongs on the status screen.
  if (existing.data !== undefined && existing.data !== null && existing.data.status !== "REJECTED") {
    return <Navigate to="/apply/status" />;
  }

  const errors: ApplicationErrors = validateApplicationDraft(form);
  const hasErrors = Object.keys(errors).length > 0;
  const set = (key: keyof ApplicationForm) => (e: { target: { value: string } }) => setForm((prev) => ({ ...prev, [key]: e.target.value }));
  const fieldError = (key: keyof ApplicationErrors) => {
    const code = errors[key];
    return touched && code !== undefined ? t(`apply.err.${code}`) : undefined;
  };

  const onSubmit = (event: FormEvent) => {
    event.preventDefault();
    setTouched(true);
    if (!hasErrors) submit.mutate();
  };

  return (
    <main className="mx-auto flex min-h-screen max-w-[720px] flex-col gap-4 bg-page px-6 py-10 text-ink">
      <header className="flex items-center justify-between">
        <Logo />
        <span className="text-sm text-dim">{t("apply.title")}</span>
      </header>
      {submit.isError && (
        <p role="alert" className="text-sm text-red-600">
          {submit.error instanceof SellerApiError && submit.error.code === "VALIDATION_FAILED" ? t("apply.serverInvalid") : t("apply.submitError")}
        </p>
      )}
      <form onSubmit={onSubmit} noValidate className="flex flex-col gap-4">
        <Panel title={t("apply.businessTitle")}>
          <Field label={t("apply.businessType")} error={fieldError("businessType")}>
            <select value={form.businessType} onChange={set("businessType")} className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm">
              <option value="">{t("apply.pickOne")}</option>
              <option value="INDIVIDUAL">{t("apply.typeIndividual")}</option>
              <option value="CORP">{t("apply.typeCorp")}</option>
            </select>
          </Field>
          <Field label={t("apply.displayName")} error={fieldError("displayName")}>
            <TextInput value={form.displayName} onChange={set("displayName")} invalid={fieldError("displayName") !== undefined} />
          </Field>
          <Field label={t("apply.regNo")} error={fieldError("regNo")} hint={t("apply.regNoHint")}>
            <TextInput inputMode="numeric" value={form.regNo} onChange={set("regNo")} invalid={fieldError("regNo") !== undefined} />
          </Field>
          <Field label={t("apply.salesRegNo")}>
            <TextInput value={form.salesRegNo} onChange={set("salesRegNo")} />
          </Field>
        </Panel>
        <Panel title={t("apply.contactTitle")}>
          <Field label={t("apply.representative")} error={fieldError("representative")}>
            <TextInput value={form.representative} onChange={set("representative")} invalid={fieldError("representative") !== undefined} />
          </Field>
          <Field label={t("apply.contact")} error={fieldError("contact")}>
            <TextInput value={form.contact} onChange={set("contact")} invalid={fieldError("contact") !== undefined} />
          </Field>
        </Panel>
        <Panel title={t("apply.addressTitle")}>
          <Field label={t("apply.postalCode")} error={fieldError("postalCode")}>
            <TextInput inputMode="numeric" value={form.postalCode} onChange={set("postalCode")} invalid={fieldError("postalCode") !== undefined} />
          </Field>
          <Field label={t("apply.road")} error={fieldError("road")}>
            <TextInput value={form.road} onChange={set("road")} invalid={fieldError("road") !== undefined} />
          </Field>
          <Field label={t("apply.detail")}>
            <TextInput value={form.detail} onChange={set("detail")} />
          </Field>
        </Panel>
        <div>
          <Button type="submit" size="md" disabled={submit.isPending}>
            {t("apply.submit")}
          </Button>
        </div>
      </form>
    </main>
  );
}
