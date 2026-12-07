import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useParams, useNavigate } from "@tanstack/react-router";
import { useState, type FormEvent } from "react";
import { api, env } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { CampaignDraft } from "../api/types";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Field, Loading, Failed, Muted, Panel, PageTitle, TextArea } from "../ui/primitives";
import { PreviewFrame } from "./PreviewFrame";
import { t } from "../i18n/useT";
import { formatKrw } from "../i18n/format";

const EMPTY: CampaignDraft = { title: "", budgetKrw: 0, startsAt: "", endsAt: "", html: "" };

export function CampaignsScreen() {
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle aside={<Link to="/campaigns/$id" params={{ id: "new" }} className="glass min-h-11 px-4 py-2.5 font-semibold">{t("cn.campaignNew")}</Link>}>
          {t("o.marketing")}
        </PageTitle>
        <CursorList
          queryKey={["campaigns"]}
          fetchPage={async () => api.campaigns()}
          emptyLabel={t("o.queueEmpty")}
          renderItem={(c) => (
            <Link to="/campaigns/$id" params={{ id: c.id }} className="block">
              <Panel className="flex flex-wrap items-center justify-between gap-2">
                <span className="font-medium">{c.title}</span>
                <span className="flex items-center gap-3 text-sm">
                  <span className="tabular-nums text-saffron">{formatKrw(c.budgetKrw)}</span>
                  <Badge label={c.status === "ACTIVE" ? t("cn.campaignActive") : c.status === "ENDED" ? t("cn.campaignEnded") : t("st.DRAFT")} />
                </span>
              </Panel>
            </Link>
          )}
        />
      </>
    )}</Gate>
  );
}

export function CampaignEditorScreen() {
  return <Gate min="STAFF">{() => <CampaignEditor />}</Gate>;
}

function CampaignEditor() {
  const { id = "new" } = useParams({ strict: false });
  const isNew = id === "new";
  const qc = useQueryClient();
  const navigate = useNavigate();
  const [draft, setDraft] = useState<CampaignDraft | null>(null);
  const [saved, setSaved] = useState(0);
  const [error, setError] = useState<string>();
  const existing = useQuery({ queryKey: ["campaigns", "one", id], queryFn: () => api.campaign(id), enabled: !isNew });
  if (!isNew && existing.isPending) return <Loading label={t("c.loading")} />;
  if (!isNew && existing.isError) return <Failed message={errorMessage(existing.error)} retryLabel={t("c.retry")} onRetry={() => void existing.refetch()} />;
  const current = draft ?? existing.data ?? EMPTY;
  const set = <K extends keyof CampaignDraft>(key: K, value: CampaignDraft[K]) => setDraft({ ...current, [key]: value });

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError(undefined);
    try {
      const res = await api.saveCampaign(isNew ? null : id, current);
      await qc.invalidateQueries({ queryKey: ["campaigns"] });
      setSaved((n) => n + 1);
      if (isNew) await navigate({ to: "/campaigns/$id", params: { id: res.id } });
    } catch (err) {
      setError(errorMessage(err));
    }
  };

  return (
    <>
      <PageTitle>{isNew ? t("cn.campaignNew") : current.title || id}</PageTitle>
      <div className="grid gap-4 lg:grid-cols-2">
        <Panel strong>
          <form onSubmit={(e) => void submit(e)} className="flex flex-col gap-4">
            <Field label={t("cn.campaignTitle")} required value={current.title} onChange={(e) => set("title", e.target.value)} />
            <Field label={t("cn.campaignBudget")} type="number" min={0} step={1} value={current.budgetKrw}
              onChange={(e) => set("budgetKrw", Math.max(0, Math.trunc(Number(e.target.value) || 0)))} />
            <div className="grid grid-cols-2 gap-3">
              <Field label={t("cn.campaignStart")} type="date" value={current.startsAt} onChange={(e) => set("startsAt", e.target.value)} />
              <Field label={t("cn.campaignEnd")} type="date" value={current.endsAt} onChange={(e) => set("endsAt", e.target.value)} />
            </div>
            <TextArea label={t("cn.campaignHtml")} value={current.html} onChange={(e) => set("html", e.target.value)} />
            <Muted>{t("cn.campaignHtmlHint")}</Muted>
            {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
            <Button type="submit" disabled={!current.title.trim()}>{t("cn.campaignSave")}</Button>
          </form>
        </Panel>
        <Panel>
          <h2 className="mb-3 font-semibold">{t("cn.campaignPreview")}</h2>
          {isNew ? <Muted>{t("cn.campaignHtmlHint")}</Muted> : <PreviewFrame src={`${env.adsOrigin}/v1/preview/${id}?r=${saved}`} />}
        </Panel>
      </div>
    </>
  );
}
