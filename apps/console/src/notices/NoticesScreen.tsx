import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createNoticeApi, type NoticeAudience, type TranslationPreview } from "../api/notices";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { isValidNotice, NOTICE_BODY_MAX, NOTICE_TITLE_MAX } from "./noticeRules";

const noticeApi = createNoticeApi(createApiClient(env, navigator.language));
const AUDIENCES: NoticeAudience[] = ["CONSUMER", "SELLER"];

export function NoticesScreen() {
  return <Gate min="ADMIN">{() => <NoticesView />}</Gate>;
}

function NoticesView() {
  const qc = useQueryClient();
  const [audience, setAudience] = useState<NoticeAudience>("CONSUMER");
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [preview, setPreview] = useState<TranslationPreview | null>(null);
  const [notice, setNotice] = useState<string>();
  const list = useQuery({ queryKey: ["admin-notices", audience], queryFn: () => noticeApi.list(audience) });
  const ready = isValidNotice(title, body);
  const isConsumer = audience === "CONSUMER";

  const publish = useMutation({
    mutationFn: () => noticeApi.publish({ audience, title: title.trim(), body: body.trim() }),
    onSuccess: async () => {
      setTitle("");
      setBody("");
      setPreview(null);
      setNotice(t("notices.published"));
      await qc.invalidateQueries({ queryKey: ["admin-notices"] });
    },
  });
  const previewer = useMutation({ mutationFn: () => noticeApi.previewTranslation(title.trim(), body.trim()), onSuccess: setPreview });

  const switchTo = (next: NoticeAudience) => {
    setAudience(next);
    setPreview(null);
    setNotice(undefined);
  };

  return (
    <>
      <PageTitle>{t("notices.title")}</PageTitle>
      <div role="group" aria-label={t("notices.title")} className="mb-4 flex gap-2">
        {AUDIENCES.map((a) => (
          <Button key={a} variant="ghost" aria-pressed={audience === a} onClick={() => switchTo(a)}>
            {t(a === "CONSUMER" ? "notices.tabConsumer" : "notices.tabSeller")}
          </Button>
        ))}
      </div>
      <div className="grid gap-4 md:grid-cols-2">
        <Panel className="flex flex-col gap-3">
          <Muted>{t(isConsumer ? "notices.consumerHint" : "notices.sellerHint")}</Muted>
          <Field label={t("notices.titleField")} maxLength={NOTICE_TITLE_MAX} value={title} onChange={(e) => setTitle(e.target.value)} />
          <TextArea label={t("notices.bodyField")} maxLength={NOTICE_BODY_MAX} value={body} onChange={(e) => setBody(e.target.value)} />
          {isConsumer ? (
            <Button variant="ghost" disabled={!ready || previewer.isPending} onClick={() => previewer.mutate()}>
              {t("notices.preview")}
            </Button>
          ) : null}
          {previewer.isError ? <Muted>{t("notices.previewFailed")}</Muted> : null}
          {isConsumer ? <PreviewBlock preview={preview} /> : null}
          {publish.isError ? <Failed message={errorMessage(publish.error)} retryLabel={t("c.retry")} onRetry={() => publish.reset()} /> : null}
          {notice && !publish.isPending ? <Muted>{notice}</Muted> : null}
          <div className="flex justify-end">
            <Button disabled={!ready || publish.isPending} onClick={() => publish.mutate()}>{t("notices.publish")}</Button>
          </div>
        </Panel>
        <Panel className="flex flex-col gap-2">
          {list.isPending ? <Loading label={t("c.loading")} /> : null}
          {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} /> : null}
          {list.data?.length === 0 ? <Muted>{t("notices.empty")}</Muted> : null}
          <ul className="flex flex-col gap-2">
            {(list.data ?? []).map((n) => (
              <li key={n.id} className="flex items-center justify-between gap-2 text-sm">
                <span className="font-medium">{n.titleKo}</span>
                <span className="flex items-center gap-2">
                  {isConsumer ? <Badge label={t(n.titleEn ? "notices.translated" : "notices.original")} /> : null}
                  <time className="tabular-nums text-dim">{new Date(n.publishedAt).toLocaleDateString()}</time>
                </span>
              </li>
            ))}
          </ul>
        </Panel>
      </div>
    </>
  );
}

function PreviewBlock({ preview }: { preview: TranslationPreview | null }) {
  if (preview === null) return <Muted>{t("notices.previewEmpty")}</Muted>;
  return (
    <div className="rounded-xl border border-black/10 p-3 text-sm">
      <p className="font-semibold">{t("notices.previewTitle")}: {preview.title}</p>
      <p className="whitespace-pre-line">{preview.body}</p>
      {preview.translated ? null : <Muted>{t("notices.previewFailed")}</Muted>}
    </div>
  );
}
