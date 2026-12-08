import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { createNoticeApi, type NoticeAudience } from "../api/notices";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { validateNotice, type NoticeError } from "./noticeRules";

const noticeApi = createNoticeApi(createApiClient(env, navigator.language));

/** Consumer notices are translated on save; seller notices go out in Korean with AlimTalk (A-23). */
export function NoticeAdminScreen() {
  return <Gate min="ADMIN">{() => <NoticeAdmin />}</Gate>;
}

function NoticeAdmin() {
  const qc = useQueryClient();
  const [audience, setAudience] = useState<NoticeAudience>("CONSUMER");
  const [title, setTitle] = useState("");
  const [body, setBody] = useState("");
  const [error, setError] = useState<NoticeError | null>(null);
  const recent = useQuery({ queryKey: ["notices", "recent"], queryFn: () => noticeApi.recent() });
  const publish = useMutation({
    mutationFn: (v: { title: string; body: string }) => noticeApi.publish(audience, v.title, v.body),
    onSuccess: () => {
      setTitle("");
      setBody("");
      void qc.invalidateQueries({ queryKey: ["notices"] });
    },
  });
  const submit = (e: FormEvent) => {
    e.preventDefault();
    const v = validateNotice(title, body);
    if (!v.ok) return setError(v.error);
    setError(null);
    publish.mutate({ title: v.title, body: v.body });
  };
  return (
    <>
      <PageTitle>{t("notices.admin.title")}</PageTitle>
      <div role="tablist" className="mb-4 flex gap-2">
        {(["CONSUMER", "SELLER"] as const).map((a) => (
          <Button key={a} variant={audience === a ? "primary" : "ghost"} role="tab" aria-selected={audience === a} onClick={() => setAudience(a)}>
            {t(`notices.admin.audience.${a}`)}
          </Button>
        ))}
      </div>
      <form onSubmit={submit} className="mb-6 flex flex-col gap-2">
        <Field label={t("notices.admin.titleLabel")} value={title} onChange={(e) => setTitle(e.target.value)} />
        <TextArea label={t("notices.admin.bodyLabel")} value={body} onChange={(e) => setBody(e.target.value)} />
        <Muted>{t(audience === "CONSUMER" ? "notices.admin.consumerHint" : "notices.admin.sellerHint")}</Muted>
        {error ? <Muted>{t(`notices.admin.error.${error}`)}</Muted> : null}
        <Gate min="ADMIN">{() => <Button type="submit" disabled={publish.isPending}>{t("notices.admin.publish")}</Button>}</Gate>
        {publish.isError ? <Failed message={errorMessage(publish.error)} retryLabel={t("c.retry")} onRetry={() => publish.reset()} /> : null}
      </form>
      {recent.isPending ? <Loading label={t("c.loading")} /> : null}
      {recent.isError ? <Failed message={errorMessage(recent.error)} retryLabel={t("c.retry")} onRetry={() => void recent.refetch()} /> : null}
      <ul className="flex flex-col gap-2">
        {(recent.data ?? []).map((n) => (
          <li key={n.id}>
            <Panel className="flex flex-col gap-1 text-sm">
              <div className="flex items-center justify-between gap-2">
                <span className="font-medium">{n.titleKo}</span>
                <Badge label={t(`notices.admin.audience.${n.audience}`)} />
              </div>
              {n.titleEn ? <Muted>EN · {n.titleEn}</Muted> : null}
            </Panel>
          </li>
        ))}
      </ul>
    </>
  );
}
