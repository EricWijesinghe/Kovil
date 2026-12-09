import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { client } from "../api/instance";
import { createCommunityApi, type CommunityRestrictionKind, type ReportedPost } from "../api/community";
import { errorMessage } from "../api/errors";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { Gate } from "../ui/Gate";
import { ReasonModal } from "../ui/ReasonModal";
import { Badge, Button, EmptyState, Failed, Loading, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";

const communityApi = createCommunityApi(client);
const REPORTS_KEY = ["community-reports"];

/** Reported and hidden community posts (STAFF). Hide, restore and delete need community:moderate; member sanctions need community:sanction (ADMIN). */
export function CommunityScreen() {
  return (
    <Gate min="STAFF" perm="community:moderate">
      {() => <CommunityView />}
    </Gate>
  );
}

function CommunityView() {
  const perms = usePermissions(true);
  const canSanction = hasPermission(perms.data, "community:sanction");
  const q = useQuery({ queryKey: REPORTS_KEY, queryFn: () => communityApi.reports(50) });
  return (
    <>
      <PageTitle>{t("cmod.title")}</PageTitle>
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data && q.data.length === 0 ? <EmptyState label={t("cmod.empty")} /> : null}
      <div className="flex flex-col gap-3">
        {q.data?.map((post) => <ReportedRow key={post.postId} post={post} canSanction={canSanction} />)}
      </div>
    </>
  );
}

function ReportedRow({ post, canSanction }: { post: ReportedPost; canSanction: boolean }) {
  const qc = useQueryClient();
  const [sanction, setSanction] = useState<CommunityRestrictionKind | null>(null);
  const refresh = () => qc.invalidateQueries({ queryKey: REPORTS_KEY });
  const act = useMutation({
    mutationFn: (job: () => Promise<unknown>) => job(),
    onSuccess: refresh,
  });
  const busy = act.isPending;
  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="text-sm text-dim">
          {t(`cmod.kind.${post.kind}`)} · {t("cmod.reports", { count: post.reportCount })}
        </span>
        <Badge label={t(`cmod.status.${post.status}`)} />
      </div>
      <p className="text-ink">{post.bodyPreview}</p>
      {act.isError ? <p role="alert" className="text-sm text-danger">{errorMessage(act.error)}</p> : null}
      <div className="flex flex-wrap gap-2">
        {post.status === "HIDDEN" ? (
          <Button variant="ghost" disabled={busy} onClick={() => act.mutate(() => communityApi.restore(post.postId))}>
            {t("cmod.restore")}
          </Button>
        ) : (
          <Button variant="ghost" disabled={busy} onClick={() => act.mutate(() => communityApi.hide(post.postId))}>
            {t("cmod.hide")}
          </Button>
        )}
        <Button variant="danger" disabled={busy} onClick={() => act.mutate(() => communityApi.remove(post.postId))}>
          {t("cmod.delete")}
        </Button>
        {canSanction ? (
          <>
            <Button variant="ghost" disabled={busy} onClick={() => setSanction("POSTING_RESTRICTED")}>{t("cmod.restrict7")}</Button>
            <Button variant="ghost" disabled={busy} onClick={() => setSanction("SUSPENDED")}>{t("cmod.suspend")}</Button>
          </>
        ) : null}
      </div>
      {sanction ? (
        <ReasonModal
          title={t(`cmod.sanction.${sanction}.title`)}
          body={t(`cmod.sanction.${sanction}.body`)}
          confirmLabel={t(`cmod.sanction.${sanction}.confirm`)}
          onConfirm={(reason) => {
            setSanction(null);
            act.mutate(() => communityApi.restrict(post.authorId, sanction, reason));
          }}
          onCancel={() => setSanction(null)}
        />
      ) : null}
    </Panel>
  );
}
