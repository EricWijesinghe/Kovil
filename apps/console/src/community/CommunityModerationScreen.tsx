import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { api, env } from "../api/instance";
import { createTrustApi, type UserSanctionKind } from "../api/trust";
import type { ReportedPost } from "../api/types";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, EmptyState, Failed, Loading, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { canDelete, canHide, canSubmitSanction, COMMUNITY_SANCTION_KINDS } from "./communityRules";

const trustApi = createTrustApi(createApiClient(env, navigator.language));
const REPORTS_KEY = ["community-reports"];

/** Reported community posts: hide or delete (points reclaimed automatically), and user sanctions (A-20). */
export function CommunityModerationScreen() {
  return (
    <Gate min="STAFF">
      {() => <CommunityQueue />}
    </Gate>
  );
}

function CommunityQueue() {
  const q = useQuery({ queryKey: REPORTS_KEY, queryFn: () => api.communityReports() });
  return (
    <>
      <PageTitle>{t("cm.title")}</PageTitle>
      {q.isPending ? <Loading label={t("c.loading")} /> : null}
      {q.isError ? <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} /> : null}
      {q.data?.length === 0 ? <EmptyState label={t("cm.empty")} /> : null}
      <div className="flex flex-col gap-3">
        {(q.data ?? []).map((post) => (
          <ReportedRow key={post.postId} post={post} />
        ))}
      </div>
    </>
  );
}

function ReportedRow({ post }: { post: ReportedPost }) {
  const qc = useQueryClient();
  const [reason, setReason] = useState("");
  const refresh = () => qc.invalidateQueries({ queryKey: REPORTS_KEY });
  const hide = useMutation({ mutationFn: () => api.hideCommunityPost(post.postId), onSuccess: refresh });
  const remove = useMutation({ mutationFn: () => api.deleteCommunityPost(post.postId), onSuccess: refresh });
  const sanction = useMutation({
    mutationFn: (kind: UserSanctionKind) =>
      trustApi.issueSanction({ subjectType: "USER", targetPublicId: post.authorId, kind, reason: reason.trim(), expiresAt: null }),
    onSuccess: () => setReason(""),
  });
  const busy = hide.isPending || remove.isPending || sanction.isPending;
  const failure = hide.error ?? remove.error ?? sanction.error;

  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <Badge label={t(`cm.kind.${post.kind}`)} />
        <Badge label={t(`cm.status.${post.status}`)} tone={post.status === "VISIBLE" ? "neutral" : "danger"} />
        <Badge label={t("cm.reports", { count: post.reportCount })} />
      </div>
      <p className="whitespace-pre-wrap">{post.bodyExcerpt}</p>
      <Muted>
        {t("cm.author")}: {post.authorId.slice(0, 8)} · {post.createdAt.slice(0, 10)}
      </Muted>
      {failure ? <Failed message={errorMessage(failure)} retryLabel={t("c.retry")} onRetry={() => { hide.reset(); remove.reset(); sanction.reset(); }} /> : null}
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" disabled={busy || !canHide(post)} onClick={() => hide.mutate()}>
          {t("cm.hide")}
        </Button>
        <Button variant="danger" disabled={busy || !canDelete(post)} onClick={() => remove.mutate()}>
          {t("cm.delete")}
        </Button>
      </div>
      <TextArea label={t("cm.reason")} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
      <div className="flex flex-wrap gap-2">
        {COMMUNITY_SANCTION_KINDS.map((kind) => (
          <Button
            key={kind}
            variant={kind === "ACCOUNT_SUSPENSION" ? "danger" : "ghost"}
            disabled={busy || !canSubmitSanction(reason)}
            onClick={() => sanction.mutate(kind)}
          >
            {t(`cm.sanction.${kind}`)}
          </Button>
        ))}
      </div>
      {canSubmitSanction(reason) ? null : <Muted>{t("cm.reasonRequired")}</Muted>}
    </Panel>
  );
}
