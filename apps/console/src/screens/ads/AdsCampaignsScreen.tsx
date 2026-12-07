import { useInfiniteQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useNavigate } from "@tanstack/react-router";
import { useState } from "react";
import { adsApi } from "../../api/growthInstance";
import { errorMessage } from "../../api/errors";
import { Gate } from "../../ui/Gate";
import { Badge, Button, Failed, Loading, Muted, PageTitle, Panel } from "../../ui/primitives";
import { CampaignForm } from "../../growth/CampaignForm";
import { t } from "../../i18n/useT";
import { formatKrw } from "../../i18n/format";

/** Campaign list with an inline create form. Edit/detail lives at /ads/campaigns/$id. */
export function AdsCampaignsScreen() {
  return <Gate min="STAFF">{() => <CampaignsView />}</Gate>;
}

function CampaignsView() {
  const [creating, setCreating] = useState(false);
  const qc = useQueryClient();
  const navigate = useNavigate();
  const list = useInfiniteQuery({
    queryKey: ["ads", "campaigns"],
    queryFn: ({ pageParam }) => adsApi.campaigns(pageParam),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
  });
  return (
    <>
      <PageTitle aside={<Button variant="ghost" onClick={() => setCreating((c) => !c)}>{t("gr.campaign.new")}</Button>}>
        {t("gr.ads.title")}
      </PageTitle>
      {creating ? (
        <div className="mb-6">
          <CampaignForm onCreated={(id) => {
            void qc.invalidateQueries({ queryKey: ["ads", "campaigns"] });
            void navigate({ to: "/ads/campaigns/$id", params: { id } });
          }} />
        </div>
      ) : null}
      <CampaignList
        pending={list.isPending}
        error={list.isError ? errorMessage(list.error) : undefined}
        items={list.data?.pages.flatMap((p) => p.items) ?? []}
        onRetry={() => void list.refetch()}
        hasMore={list.hasNextPage}
        loadingMore={list.isFetchingNextPage}
        onMore={() => void list.fetchNextPage()}
      />
    </>
  );
}

interface ListProps {
  pending: boolean;
  error?: string | undefined;
  items: { id: string; name: string; status: string; budgetKrw: number }[];
  onRetry: () => void;
  hasMore: boolean;
  loadingMore: boolean;
  onMore: () => void;
}

function CampaignList({ pending, error, items, onRetry, hasMore, loadingMore, onMore }: ListProps) {
  if (pending) return <Loading label={t("c.loading")} />;
  if (error) return <Failed message={error} retryLabel={t("c.retry")} onRetry={onRetry} />;
  if (items.length === 0) return <Muted>{t("gr.ads.empty")}</Muted>;
  return (
    <ul className="flex flex-col gap-3">
      {items.map((c) => (
        <li key={c.id}>
          <Link to="/ads/campaigns/$id" params={{ id: c.id }} className="block min-h-11">
            <Panel className="flex flex-wrap items-center justify-between gap-2">
              <span className="font-medium">{c.name}</span>
              <span className="flex items-center gap-3 text-sm">
                <span className="tabular-nums text-action-text">{formatKrw(c.budgetKrw)}</span>
                <Badge label={t(`gr.status.${c.status}`)} tone={c.status === "ACTIVE" ? "success" : "neutral"} />
              </span>
            </Panel>
          </Link>
        </li>
      ))}
      {hasMore ? <li><Button variant="ghost" disabled={loadingMore} onClick={onMore}>{t("cn.more")}</Button></li> : null}
    </ul>
  );
}
