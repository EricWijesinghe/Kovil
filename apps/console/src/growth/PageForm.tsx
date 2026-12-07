import { useState } from "react";
import type { ContentKind } from "../api/cms";
import { t } from "../i18n/useT";
import { Button, Field, Muted, Panel, TextArea } from "../ui/primitives";
import { OPTIONAL_LOCALES, REQUIRED_LOCALES, pageErrors, type PageInput } from "./cmsRules";
import { Select } from "./Select";

export const KINDS: ContentKind[] = ["blog", "news", "landing"];

interface Props {
  kind: ContentKind;
  onKindChange: (kind: ContentKind) => void;
  input: PageInput;
  onChange: (next: PageInput) => void;
  onSave: () => void;
  saving: boolean;
  error?: string | undefined;
}

/** Multilingual page form. ko and en are always shown; optional locales are added on demand. */
export function PageForm({ kind, onKindChange, input, onChange, onSave, saving, error }: Props) {
  const initial = [...REQUIRED_LOCALES, ...OPTIONAL_LOCALES.filter((l) => input.titles[l] || input.bodies[l])];
  const [shown, setShown] = useState<string[]>(initial);
  const errors = pageErrors(input);
  const set = <K extends keyof PageInput>(key: K, value: PageInput[K]) => onChange({ ...input, [key]: value });
  const setLocale = (field: "titles" | "bodies", loc: string, value: string) => set(field, { ...input[field], [loc]: value });
  const addable = OPTIONAL_LOCALES.filter((l) => !shown.includes(l));

  return (
    <Panel strong>
      <form onSubmit={(e) => { e.preventDefault(); if (!errors.length) onSave(); }} className="flex flex-col gap-4" noValidate>
        <div className="grid gap-4 sm:grid-cols-2">
          <Select label={t("gr.cms.kind")} value={kind} options={KINDS.map((k): [string, string] => [k, t(`gr.kind.${k}`)])} onChange={(v) => onKindChange(v as ContentKind)} />
          <Field label={t("gr.cms.slug")} hint={t("gr.cms.slugHint")} value={input.slug} onChange={(e) => set("slug", e.target.value)} />
        </div>
        {shown.map((loc) => (
          <LocaleBlock key={loc} loc={loc} input={input} setLocale={setLocale} />
        ))}
        {addable.length ? (
          <Select label={t("gr.cms.addLocale")} value="" options={[["", t("gr.cms.pickLocale")], ...addable.map((l): [string, string] => [l, l])]}
            onChange={(v) => v && setShown([...shown, v])} />
        ) : null}
        <SeoFields input={input} set={set} />
        <Field label={t("gr.cms.publishAt")} hint={t("gr.cms.publishAtHint")} type="datetime-local" value={input.publishAtLocal}
          onChange={(e) => set("publishAtLocal", e.target.value)} />
        {errors.length ? <Muted>{errors.map((k) => t(k)).join(" · ")}</Muted> : null}
        {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
        <Button type="submit" disabled={saving || errors.length > 0}>{t("gr.cms.save")}</Button>
      </form>
    </Panel>
  );
}

function LocaleBlock({ loc, input, setLocale }: { loc: string; input: PageInput; setLocale: (f: "titles" | "bodies", loc: string, v: string) => void }) {
  const required = (REQUIRED_LOCALES as readonly string[]).includes(loc);
  return (
    <fieldset className="glass rounded-xl p-4">
      <legend className="px-1 text-sm font-semibold">{t("gr.cms.locale", { locale: loc })}{required ? " *" : ""}</legend>
      <div className="flex flex-col gap-3">
        <Field label={t("gr.cms.pageTitle")} value={input.titles[loc] ?? ""} onChange={(e) => setLocale("titles", loc, e.target.value)} />
        <TextArea label={t("gr.cms.body")} value={input.bodies[loc] ?? ""} onChange={(e) => setLocale("bodies", loc, e.target.value)} />
        <Muted>{t("gr.cms.bodyHint")}</Muted>
      </div>
    </fieldset>
  );
}

function SeoFields({ input, set }: { input: PageInput; set: <K extends keyof PageInput>(k: K, v: PageInput[K]) => void }) {
  return (
    <div className="grid gap-4 sm:grid-cols-2">
      <Field label={t("gr.cms.seoTitle")} maxLength={70} value={input.seoTitle} onChange={(e) => set("seoTitle", e.target.value)} />
      <Field label={t("gr.cms.seoDescription")} maxLength={160} value={input.seoDescription} onChange={(e) => set("seoDescription", e.target.value)} />
    </div>
  );
}
