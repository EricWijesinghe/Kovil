import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createCommunityApi, type CommunitySanctionKind, type ReportedPost } from "../api/community";
import { client } from "../api/instance";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { canSubmitReason } from "../ops/opsRules";
import { Gate } from "../ui/Gate";
import { CursorList } from "../ui/CursorList";
import { Badge, Button, Failed, Muted, PageTitle, Panel, TextArea } from "../ui/primitives";
import { canRemove, canRestore } from "./communityRules";

const communityApi = createCommunityApi(client);
const REPORTS_KEY = ["community-reports"];

export function CommunityModerationScreen() {
  return (
    <Gate min="STAFF">{() => (
      <>
        <PageTitle>{t("communityAdmin.title")}</PageTitle>
        <CursorList
          queryKey={REPORTS_KEY}
          fetchPage={(cursor) => communityApi.reports(cursor)}
          emptyLabel={t("communityAdmin.empty")}
          renderItem={(post) => <ReportedRow post={post} />}
        />
      </>
    )}</Gate>
  );
}

function ReportedRow({ post }: { post: ReportedPost }) {
  const qc = useQueryClient();
  const [reason, setReason] = useState("");
  const m = useMutation({
    mutationFn: (job: () => Promise<void>) => job(),
    onSuccess: () => qc.invalidateQueries({ queryKey: REPORTS_KEY }),
  });
  const busy = m.isPending;
  const reasonOk = canSubmitReason(reason);
  const why = reason.trim();
  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center gap-2">
        <Badge label={t(`communityAdmin.kind.${post.kind}`)} />
        <Badge label={t(`communityAdmin.status.${post.status}`)} tone={post.status === "VISIBLE" ? "neutral" : "danger"} />
        <Badge label={t("communityAdmin.reports", { count: post.reportCount })} />
      </div>
      <p className="whitespace-pre-wrap text-ink">{post.body}</p>
      <Muted>
        {t("communityAdmin.author", { id: post.authorId })}
        {post.latestReason ? ` · ${t("communityAdmin.latestReason", { reason: post.latestReason })}` : ""}
      </Muted>
      {m.isError ? <Failed message={errorMessage(m.error)} retryLabel={t("c.retry")} onRetry={() => m.reset()} /> : null}
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" disabled={busy || post.status === "DELETED"} onClick={() => m.mutate(() => communityApi.keep(post.postId))}>
          {t("communityAdmin.keep")}
        </Button>
        {canRestore(post.status) ? (
          <Button variant="ghost" disabled={busy} onClick={() => m.mutate(() => communityApi.restore(post.postId))}>
            {t("communityAdmin.restore")}
          </Button>
        ) : null}
      </div>
      {canRemove(post.status) ? (
        <TextArea label={t("communityAdmin.reason")} maxLength={500} value={reason} onChange={(e) => setReason(e.target.value)} />
      ) : null}
      {canRemove(post.status) ? (
        <div className="flex flex-wrap gap-2">
          {post.status === "VISIBLE" ? (
            <Button variant="danger" disabled={busy || !reasonOk} onClick={() => m.mutate(() => communityApi.hide(post.postId, why))}>
              {t("communityAdmin.hide")}
            </Button>
          ) : null}
          <Button variant="danger" disabled={busy || !reasonOk} onClick={() => m.mutate(() => communityApi.remove(post.postId, why))}>
            {t("communityAdmin.remove")}
          </Button>
        </div>
      ) : null}
      <div className="flex flex-wrap gap-2">
        <SanctionButton kind="POSTING_LIMIT" disabled={busy || !reasonOk} onClick={() => m.mutate(() => communityApi.sanction(post.authorId, "POSTING_LIMIT", why))} />
        <SanctionButton kind="SUSPENSION" disabled={busy || !reasonOk} onClick={() => m.mutate(() => communityApi.sanction(post.authorId, "SUSPENSION", why))} />
      </div>
    </Panel>
  );
}

/** A posting limit is a plain action; a suspension is destructive and styled red. Both need a reason. */
function SanctionButton({ kind, disabled, onClick }: { kind: CommunitySanctionKind; disabled: boolean; onClick: () => void }) {
  return (
    <Button variant={kind === "SUSPENSION" ? "danger" : "ghost"} disabled={disabled} onClick={onClick}>
      {t(`communityAdmin.sanction.${kind}`)}
    </Button>
  );
}
