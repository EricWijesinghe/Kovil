import { useQuery } from "@tanstack/react-query";
import { Link } from "@tanstack/react-router";
import { useState } from "react";
import { cmsApi } from "../../api/growthInstance";
import { errorMessage } from "../../api/errors";
import type { ContentKind, ContentStatus, PageItem } from "../../api/cms";
import { Gate } from "../../ui/Gate";
import { Badge, Failed, Loading, Muted, PageTitle, Panel } from "../../ui/primitives";
import { t } from "../../i18n/useT";
import { KINDS } from "../../growth/PageForm";
import { Select } from "../../growth/Select";

const STATUSES: ContentStatus[] = ["DRAFT", "PUBLISHED", "ARCHIVED"];
const TONE: Record<ContentStatus, "neutral" | "success" | "saffron"> = { DRAFT: "neutral", PUBLISHED: "success", ARCHIVED: "saffron" };

export function CmsPagesScreen() {
  return <Gate min="STAFF">{() => <PagesView />}</Gate>;
}

function PagesView() {
  const [status, setStatus] = useState<ContentStatus>("DRAFT");
  const [kind, setKind] = useState<ContentKind | "all">("all");
  const pages = useQuery({ queryKey: ["cms", "pages", status], queryFn: () => cmsApi.pages(status) });
  return (
    <>
      <PageTitle aside={<Link to="/cms/pages/$id" params={{ id: "new" }} className="glass min-h-11 px-4 py-2.5 font-semibold">{t("gr.cms.new")}</Link>}>
        {t("gr.cms.title")}
      </PageTitle>
      <div className="mb-4 grid gap-4 sm:grid-cols-2">
        <Select label={t("gr.cms.statusFilter")} value={status} options={STATUSES.map((s): [string, string] => [s, t(`gr.status.${s}`)])} onChange={(v) => setStatus(v as ContentStatus)} />
        <Select label={t("gr.cms.kindFilter")} value={kind} options={[["all", t("gr.cms.allKinds")], ...KINDS.map((k): [string, string] => [k, t(`gr.kind.${k}`)])]}
          onChange={(v) => setKind(v as ContentKind | "all")} />
      </div>
      <PageList query={pages} kind={kind} />
    </>
  );
}

function PageList({ query, kind }: { query: { isPending: boolean; isError: boolean; error: unknown; data?: PageItem[] | undefined; refetch: () => unknown }; kind: ContentKind | "all" }) {
  if (query.isPending) return <Loading label={t("c.loading")} />;
  if (query.isError) return <Failed message={errorMessage(query.error)} retryLabel={t("c.retry")} onRetry={() => void query.refetch()} />;
  const items = (query.data ?? []).filter((p) => kind === "all" || p.kind === kind);
  if (items.length === 0) return <Muted>{t("gr.cms.empty")}</Muted>;
  return (
    <ul className="flex flex-col gap-3">
      {items.map((p) => (
        <li key={p.id}>
          <Link to="/cms/pages/$id" params={{ id: p.id }} className="block min-h-11">
            <Panel className="flex flex-wrap items-center justify-between gap-2">
              <span className="font-medium">{p.title.en ?? p.slug}</span>
              <span className="flex items-center gap-2 text-sm">
                <span className="text-white/70">{t(`gr.kind.${p.kind}`)}</span>
                <Badge label={t(`gr.status.${p.status}`)} tone={TONE[p.status]} />
              </span>
            </Panel>
          </Link>
        </li>
      ))}
    </ul>
  );
}
