import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type ChangeEvent } from "react";
import { api, client } from "../api/instance";
import { errorMessage } from "../api/errors";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp } from "../auth/stepUp";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { useAppConfig } from "@kovil/config/app-config";
import { settingsApi } from "../settings/api/instance";
import { BrandPreview } from "./BrandPreview";
import {
  BRAND_GROUP, BRAND_SECTIONS, LOGO_KEY, changedValues, draftErrors, draftFrom, logoFileError, type BrandDraft, type BrandField,
} from "./brandingModel";
import { LogoUploadError, uploadLogo } from "./logoUpload";

const registryKey = ["settings", "registry"] as const;

/** Entry for `/developer/branding`: app name, logo override, colours, links and legal lines. */
export function BrandingScreen() {
  return <Gate min="ADMIN">{() => <Branding />}</Gate>;
}

function Branding() {
  const registry = useQuery({ queryKey: registryKey, queryFn: () => settingsApi.registry() });
  if (registry.isPending) return <Loading label={t("c.loading")} />;
  if (registry.isError) {
    return <Failed message={errorMessage(registry.error)} retryLabel={t("c.retry")} onRetry={() => void registry.refetch()} />;
  }
  return <BrandEditor initial={draftFrom(registry.data.effective)} />;
}

const inputType = (field: BrandField): string =>
  field.kind === "url" ? "url" : field.kind === "email" ? "email" : field.kind === "phone" ? "tel" : "text";

function BrandEditor({ initial }: { initial: BrandDraft }) {
  const qc = useQueryClient();
  const live = useAppConfig();
  const { prompt, modal } = useStepUp();
  const [draft, setDraft] = useState<BrandDraft>(initial);
  const [logoUrl, setLogoUrl] = useState<string | null>(live.logo.custom ? live.logo.url : null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const errors = draftErrors(draft);
  const changes = changedValues(initial, draft);
  const dirty = Object.keys(changes).length > 0;

  const set = (key: string) => (e: ChangeEvent<HTMLInputElement>) => setDraft({ ...draft, [key]: e.target.value });

  const save = async () => {
    setBusy(true);
    setError(null);
    setNotice(null);
    try {
      await withStepUp((token) => settingsApi.save(BRAND_GROUP, changes, token ? { stepUpToken: token } : {}), prompt, api.stepUp);
      await qc.invalidateQueries({ queryKey: registryKey });
      setNotice(t("dev.brand.saved"));
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const onLogo = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = "";
    if (!file) return;
    const invalid = logoFileError(file);
    if (invalid) {
      setError(t(invalid));
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const uploaded = await uploadLogo(file, { api: client });
      setDraft((d) => ({ ...d, [LOGO_KEY]: uploaded.id }));
      setLogoUrl(uploaded.url);
      setNotice(t("dev.brand.logoReady"));
    } catch (err) {
      setError(err instanceof LogoUploadError ? t(`dev.brand.err.logo.${err.reason}`) : errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  const resetLogo = () => {
    setDraft((d) => ({ ...d, [LOGO_KEY]: "" }));
    setLogoUrl(null);
  };

  return (
    <>
      <PageTitle aside={<Button disabled={busy || !dirty || Object.keys(errors).length > 0} onClick={() => void save()}>{t("dev.brand.save")}</Button>}>
        {t("dev.brand.title")}
      </PageTitle>
      <Muted>{t("dev.brand.hint")}</Muted>
      {notice ? <p role="status" className="mt-3 text-sm">{notice}</p> : null}
      {error ? <p role="alert" className="mt-3 text-sm text-danger">{error}</p> : null}
      <div className="mt-4 grid gap-6 lg:grid-cols-[1fr_320px]">
        <div className="flex flex-col gap-4">
          <Panel>
            <h2 className="mb-3 text-base font-semibold">{t("dev.brand.section.logo")}</h2>
            <p className="mb-3 text-xs text-dim">{t("dev.brand.logoHint")}</p>
            <div className="flex flex-wrap items-center gap-2">
              <label className="inline-flex h-10 cursor-pointer items-center rounded-[10px] border border-[#cccccc] bg-white px-4 text-sm font-bold text-ink">
                {t("dev.brand.logoUpload")}
                <input type="file" accept="image/png,image/jpeg,image/webp" className="sr-only" disabled={busy} onChange={(e) => void onLogo(e)} />
              </label>
              {draft[LOGO_KEY] ? <Button variant="ghost" disabled={busy} onClick={resetLogo}>{t("dev.brand.logoReset")}</Button> : null}
            </div>
          </Panel>
          {BRAND_SECTIONS.map((section) => (
            <Panel key={section.id}>
              <h2 className="mb-3 text-base font-semibold">{t(`dev.brand.section.${section.id}`)}</h2>
              <div className="grid gap-3 md:grid-cols-2">
                {section.fields.map((f) => (
                  <div key={f.key} className="flex flex-col gap-1">
                    <Field label={t(`dev.brand.field.${f.key}`)} type={inputType(f)} value={draft[f.key] ?? ""} maxLength={f.max}
                      placeholder={f.kind === "color" ? "#111111" : f.kind === "url" ? "https://" : undefined}
                      aria-invalid={errors[f.key] !== undefined} onChange={set(f.key)} />
                    {errors[f.key] ? <span className="text-xs text-danger">{t(errors[f.key] as string)}</span> : null}
                  </div>
                ))}
              </div>
            </Panel>
          ))}
        </div>
        <div className="lg:sticky lg:top-6 lg:self-start">
          <BrandPreview draft={draft} logoUrl={draft[LOGO_KEY] ? logoUrl : null} />
        </div>
      </div>
      {modal}
    </>
  );
}
