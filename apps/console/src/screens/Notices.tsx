import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { createNoticeApi, type NoticeAudience, type NoticeDraft } from "../api/notices";
import { client } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Field, Muted, Panel, PageTitle, TabBar, TextArea } from "../ui/primitives";
import { t } from "../i18n/useT";

const noticeApi = createNoticeApi(client);
const LOCALE_CHIPS = [
  { code: "en", label: "English" },
  { code: "vi", label: "Tiếng Việt" },
  { code: "zh-Hans", label: "中文" },
  { code: "ja", label: "日本語" },
] as const;

/** A-23: Korean notices for consumers (with auto-translation preview) and sellers (AlimTalk). */
export function NoticesScreen() {
  return (
    <Gate min="STAFF" perm="content:publish">
      {() => <NoticesView />}
    </Gate>
  );
}

function NoticesView() {
  const [audience, setAudience] = useState<NoticeAudience>("CONSUMER");
  return (
    <>
      <PageTitle>{t("notice.title")}</PageTitle>
      <TabBar
        label={t("notice.title")}
        items={[
          { key: "CONSUMER" as const, text: t("notice.tab.consumer") },
          { key: "SELLER" as const, text: t("notice.tab.seller") },
        ]}
        value={audience}
        onChange={setAudience}
      />
      <NoticeComposer key={audience} audience={audience} />
    </>
  );
}

function NoticeComposer({ audience }: { audience: NoticeAudience }) {
  const qc = useQueryClient();
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [inboxCopy, setInboxCopy] = useState(true);
  const publish = useMutation({
    mutationFn: (draft: NoticeDraft) => noticeApi.publish(draft),
    onSuccess: () => {
      setTitle("");
      setBody("");
      void qc.invalidateQueries({ queryKey: ["notices", audience] });
    },
  });
  const canPublish = title.trim().length > 0 && body.trim().length > 0 && !publish.isPending;
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      <Panel className="flex flex-col gap-3">
        <p className="font-medium text-ink">{t("notice.compose")}</p>
        <Field label={t("notice.titleKo")} value={title} onChange={(e) => setTitle(e.target.value)} />
        <TextArea
          label={t("notice.bodyKo")}
          rows={6}
          value={body}
          onChange={(e) => setBody(e.target.value)}
        />
        {audience === "CONSUMER" ? (
          <label className="flex items-center gap-2 text-sm text-ink">
            <input type="checkbox" checked={inboxCopy} onChange={(e) => setInboxCopy(e.target.checked)} />
            {t("notice.inboxCopy")}
          </label>
        ) : (
          <Muted>{t("notice.alimtalkGap")}</Muted>
        )}
        {publish.isError ? (
          <p role="alert" className="text-sm text-danger">
            {errorMessage(publish.error)}
          </p>
        ) : null}
        {publish.isSuccess ? <Muted>{t("notice.published")}</Muted> : null}
        <Muted>{t("notice.deliveryGap")}</Muted>
        <div className="flex justify-end">
          <Button
            disabled={!canPublish}
            onClick={() =>
              publish.mutate({
                audience,
                title: title.trim(),
                body: body.trim(),
                inboxCopy: audience === "CONSUMER" && inboxCopy,
              })
            }
          >
            {t("notice.publish")}
          </Button>
        </div>
      </Panel>
      {audience === "CONSUMER" ? (
        <TranslationPreview body={body} />
      ) : (
        <SellerPreview title={title} body={body} />
      )}
      <div className="lg:col-span-2">
        <RecentNotices audience={audience} />
      </div>
    </div>
  );
}

function RecentNotices({ audience }: { audience: NoticeAudience }) {
  const q = useQuery({ queryKey: ["notices", audience], queryFn: () => noticeApi.list(audience) });
  return (
    <Panel className="flex flex-col gap-2">
      <p className="font-medium text-ink">{t("notice.recent")}</p>
      {q.isError ? (
        <p role="alert" className="text-sm text-danger">
          {errorMessage(q.error)}
        </p>
      ) : null}
      {q.data && q.data.length === 0 ? <Muted>{t("notice.recentEmpty")}</Muted> : null}
      <ul className="flex flex-col gap-1 text-sm text-ink">
        {q.data?.map((n) => (
          <li key={n.id} className="flex justify-between gap-3 border-t border-hairline py-2">
            <span className="truncate">{n.title}</span>
            <span className="shrink-0 tabular-nums text-dim">{n.createdAt.slice(0, 10)}</span>
          </li>
        ))}
      </ul>
    </Panel>
  );
}

function TranslationPreview({ body }: { body: string }) {
  const [locale, setLocale] = useState<string>(LOCALE_CHIPS[0].code);
  const [text, setText] = useState<string | null>(null);
  const preview = useMutation({
    mutationFn: (args: { body: string; locale: string }) => noticeApi.preview(args.body, args.locale),
    onSuccess: (res) => setText(res.text),
  });
  const choose = (code: string) => {
    setLocale(code);
    if (body.trim()) preview.mutate({ body: body.trim(), locale: code });
  };
  return (
    <Panel className="flex flex-col gap-3">
      <p className="font-medium text-ink">{t("notice.previewTitle")}</p>
      <div className="flex flex-wrap gap-2">
        {LOCALE_CHIPS.map((chip) => (
          <button
            key={chip.code}
            type="button"
            aria-pressed={chip.code === locale}
            onClick={() => choose(chip.code)}
            className={`rounded-full border px-3 py-1 text-sm ${chip.code === locale ? "border-ink bg-ink text-white" : "border-hairline text-ink"}`}
          >
            {chip.label}
          </button>
        ))}
      </div>
      <div className="rounded-lg border border-hairline p-3 text-sm text-ink">
        {preview.isError ? (
          <p role="alert" className="text-danger">
            {errorMessage(preview.error)}
          </p>
        ) : null}
        {preview.isPending ? <Muted>{t("c.loading")}</Muted> : null}
        {!preview.isPending && text !== null ? <p className="whitespace-pre-line">{text}</p> : null}
        {!preview.isPending && text === null ? <Muted>{t("notice.previewEmpty")}</Muted> : null}
      </div>
      <Muted>{t("notice.previewNote")}</Muted>
    </Panel>
  );
}

function SellerPreview({ title, body }: { title: string; body: string }) {
  return (
    <Panel className="flex flex-col gap-3">
      <p className="font-medium text-ink">{t("notice.sellerPreviewTitle")}</p>
      <div className="rounded-lg border border-hairline p-3 text-sm text-ink">
        <p className="font-medium">{title.trim() || "—"}</p>
        <p className="whitespace-pre-line">{body.trim() || "—"}</p>
      </div>
      <Muted>{t("notice.alimtalkGap")}</Muted>
    </Panel>
  );
}
