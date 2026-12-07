import { useState, type FormEvent } from "react";
import { adsApi } from "../api/growthInstance";
import { errorMessage } from "../api/errors";
import type { CreativeKind, CreativeRequest } from "../api/ads";
import { t } from "../i18n/useT";
import { Button, Field, Muted, Panel, TextArea } from "../ui/primitives";
import { creativeErrors } from "./adsRules";
import { CreativePreview } from "./CreativePreview";
import { Select } from "./Select";

const EMPTY: CreativeRequest = { kind: "BLOCK", variant: "A", locale: "en", headline: "", cta: "", imageUrl: "", ctaUrl: "", html: "" };

/** Creative create in REVIEW state; HTML preview is sandboxed (CreativePreview). Staff approve later in the detail screen. */
export function CreativeForm({ campaignId, onCreated }: { campaignId: string; onCreated: () => void }) {
  const [draft, setDraft] = useState<CreativeRequest>(EMPTY);
  const [error, setError] = useState<string>();
  const set = <K extends keyof CreativeRequest>(key: K, value: CreativeRequest[K]) => setDraft((d) => ({ ...d, [key]: value }));
  const errors = creativeErrors(draft);

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    if (errors.length) return;
    setError(undefined);
    try {
      await adsApi.createCreative(campaignId, draft);
      setDraft(EMPTY);
      onCreated();
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  return (
    <Panel>
      <form onSubmit={(e) => void submit(e)} className="grid gap-4 sm:grid-cols-2" noValidate>
        <Select label={t("gr.creative.kind")} value={draft.kind} options={[["BLOCK", t("gr.creative.block")], ["HTML", t("gr.creative.html")]]}
          onChange={(v) => set("kind", v as CreativeKind)} />
        <Field label={t("gr.creative.variant")} value={draft.variant ?? ""} onChange={(e) => set("variant", e.target.value)} />
        <Field label={t("gr.creative.locale")} value={draft.locale ?? ""} onChange={(e) => set("locale", e.target.value)} />
        {draft.kind === "BLOCK" ? <BlockFields draft={draft} set={set} /> : null}
        {draft.kind === "HTML" ? (
          <>
            <TextArea label={t("gr.creative.html")} value={draft.html ?? ""} onChange={(e) => set("html", e.target.value)} />
            <CreativePreview html={draft.html ?? ""} />
          </>
        ) : null}
        <div className="sm:col-span-2 flex flex-col gap-2">
          {errors.length ? <Muted>{errors.map((k) => t(k)).join(" · ")}</Muted> : null}
          {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
          <Button type="submit" disabled={errors.length > 0}>{t("gr.creative.save")}</Button>
        </div>
      </form>
    </Panel>
  );
}

type Setter = <K extends keyof CreativeRequest>(key: K, value: CreativeRequest[K]) => void;

function BlockFields({ draft, set }: { draft: CreativeRequest; set: Setter }) {
  return (
    <>
      <Field label={t("gr.creative.headline")} maxLength={60} value={draft.headline ?? ""} onChange={(e) => set("headline", e.target.value)} />
      <Field label={t("gr.creative.cta")} maxLength={20} value={draft.cta ?? ""} onChange={(e) => set("cta", e.target.value)} />
      <Field label={t("gr.creative.imageUrl")} type="url" value={draft.imageUrl ?? ""} onChange={(e) => set("imageUrl", e.target.value)} />
      <Field label={t("gr.creative.ctaUrl")} type="url" value={draft.ctaUrl ?? ""} onChange={(e) => set("ctaUrl", e.target.value)} />
    </>
  );
}
