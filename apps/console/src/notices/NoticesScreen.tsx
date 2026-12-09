import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createNoticeApi, type NoticeAudience } from "../api/notices";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Button, EmptyState, Failed, Field, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { AUDIENCE_TABS, canPublishNotice, PREVIEW_LOCALES } from "./noticeRules";

const api = createNoticeApi(createApiClient(env, navigator.language));

export function NoticesScreen() {
  return <Gate min="ADMIN">{() => <NoticesView />}</Gate>;
}

function NoticesView() {
  const qc = useQueryClient();
  const [audience, setAudience] = useState<NoticeAudience>("CONSUMER");
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [inApp, setInApp] = useState(true);
  const [preview, setPreview] = useState<{ locale: string; text: string } | null>(null);
  const list = useQuery({ queryKey: ["notices", audience], queryFn: () => api.list(audience) });

  const publish = useMutation({
    mutationFn: () => api.publish({ audience, title: title.trim(), body: body.trim(), inApp }),
    onSuccess: () => {
      setTitle("");
      setBody("");
      setPreview(null);
      void qc.invalidateQueries({ queryKey: ["notices"] });
    },
  });
  const translate = useMutation({
    mutationFn: (locale: string) => api.translatePreview(body.trim(), locale).then((r) => ({ locale, text: r.text })),
    onSuccess: setPreview,
  });

  const submit = (e: FormEvent) => {
    e.preventDefault();
    if (canPublishNotice(title, body)) publish.mutate();
  };

  return (
    <>
      <PageTitle>{t("notice.title")}</PageTitle>
      <div role="tablist" aria-label={t("notice.audience")} className="mb-4 flex gap-2">
        {AUDIENCE_TABS.map((tab) => (
          <Button key={tab} variant="ghost" role="tab" aria-selected={audience === tab} onClick={() => setAudience(tab)}>
            {t(tab === "CONSUMER" ? "notice.consumer" : "notice.seller")}
          </Button>
        ))}
      </div>
      <Panel className="mb-6">
        <form onSubmit={submit} className="flex flex-col gap-3">
          <Field label={t("notice.noticeTitle")} value={title} onChange={(e) => setTitle(e.target.value)} />
          <TextArea label={t("notice.body")} value={body} onChange={(e) => setBody(e.target.value)} />
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={inApp} onChange={(e) => setInApp(e.target.checked)} />
            {t("notice.inApp")}
          </label>
          <div className="flex flex-wrap items-center gap-2" aria-label={t("notice.translatePreview")}>
            {PREVIEW_LOCALES.map((loc) => (
              <Button
                key={loc.code}
                variant="ghost"
                disabled={!loc.available || body.trim().length === 0 || translate.isPending}
                title={loc.available ? undefined : t("notice.previewUnavailable")}
                onClick={() => translate.mutate(loc.code)}
              >
                {loc.label}
              </Button>
            ))}
          </div>
          {preview ? <Muted>{preview.text}</Muted> : null}
          {translate.isError ? <Failed message={errorMessage(translate.error)} retryLabel={t("c.retry")} onRetry={() => translate.reset()} /> : null}
          <Button type="submit" className="self-start" disabled={!canPublishNotice(title, body) || publish.isPending}>
            {t("notice.publish")}
          </Button>
          {publish.isError ? <Failed message={errorMessage(publish.error)} retryLabel={t("c.retry")} onRetry={() => publish.reset()} /> : null}
        </form>
      </Panel>
      {list.isPending ? <Loading label={t("c.loading")} /> : null}
      {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} /> : null}
      {list.data && list.data.length === 0 ? <EmptyState label={t("notice.empty")} /> : null}
      <ul className="flex flex-col gap-2">
        {(list.data ?? []).map((n) => (
          <li key={n.id}>
            <Panel className="flex flex-col gap-1">
              <span className="font-medium">{n.title}</span>
              <span className="text-xs text-dim tabular-nums">
                {n.publishedAt.slice(0, 10)} · {n.inApp ? t("notice.inAppOn") : t("notice.inAppOff")}
              </span>
            </Panel>
          </li>
        ))}
      </ul>
    </>
  );
}
