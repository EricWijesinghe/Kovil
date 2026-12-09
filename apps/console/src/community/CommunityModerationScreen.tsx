import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { createCommunityApi, type ModerationAction, type ReportedPost } from "../api/community";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createTrustApi } from "../api/trust";
import { t } from "../i18n/useT";
import { sanctionDraftError } from "../trust/trustRules";
import { canDelete, canHide } from "./communityRules";
import { CursorList } from "../ui/CursorList";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, PageTitle, Panel, TextArea } from "../ui/primitives";

const communityApi = createCommunityApi(createApiClient(env, navigator.language));
const trustApi = createTrustApi(createApiClient(env, navigator.language));
const QUEUE_KEY = ["community-reports"];
const RESTRICTION_KINDS = ["POSTING_RESTRICTION", "ACCOUNT_SUSPENSION"] as const;

/** Staff community moderation: reported posts, hide or delete, and author sanctions. */
export function CommunityModerationScreen() {
  return <Gate min="STAFF">{() => <CommunityView />}</Gate>;
}

function CommunityView() {
  return (
    <>
      <PageTitle>{t("communityMod.title")}</PageTitle>
      <div className="flex flex-col gap-3">
        <CursorList
          queryKey={QUEUE_KEY}
          fetchPage={(cursor) => communityApi.reports(cursor)}
          emptyLabel={t("communityMod.empty")}
          renderItem={(post) => <ReportRow post={post} />}
        />
      </div>
    </>
  );
}

function ReportRow({ post }: { post: ReportedPost }) {
  const qc = useQueryClient();
  const moderate = useMutation({
    mutationFn: (action: ModerationAction) => communityApi.moderate(post.id, action),
    onSuccess: () => void qc.invalidateQueries({ queryKey: QUEUE_KEY }),
  });
  return (
    <Panel className="flex flex-col gap-2">
      <div className="flex flex-wrap items-center justify-between gap-2 text-sm">
        <span className="tabular-nums text-dim">
          {post.id.slice(0, 8)} · {t(`communityMod.kind.${post.kind}`)} · {t("communityMod.reports", { count: post.reportCount })}
        </span>
        <Badge label={t(`communityMod.status.${post.status}`)} />
      </div>
      <p className="whitespace-pre-line text-sm">{post.body}</p>
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" disabled={moderate.isPending || !canHide(post)} onClick={() => moderate.mutate("HIDE")}>
          {t("communityMod.hide")}
        </Button>
        <Button variant="danger" disabled={moderate.isPending || !canDelete(post)} onClick={() => moderate.mutate("DELETE")}>
          {t("communityMod.delete")}
        </Button>
      </div>
      {moderate.isError ? <Failed message={errorMessage(moderate.error)} retryLabel={t("c.retry")} onRetry={() => moderate.reset()} /> : null}
      <Gate min="ADMIN">{() => <AuthorSanctionForm authorId={post.authorId} />}</Gate>
    </Panel>
  );
}

/** Posting restriction and suspension are ADMIN actions; the server enforces trust:sanction:write. */
function AuthorSanctionForm({ authorId }: { authorId: string }) {
  const [kind, setKind] = useState<(typeof RESTRICTION_KINDS)[number]>("POSTING_RESTRICTION");
  const [reason, setReason] = useState("");
  const [formError, setFormError] = useState<string | null>(null);
  const qc = useQueryClient();
  const issue = useMutation({
    mutationFn: () =>
      trustApi.issueSanction({ subjectType: "USER", targetPublicId: authorId, kind, reason: reason.trim(), expiresAt: null }),
    onSuccess: () => {
      setReason("");
      void qc.invalidateQueries({ queryKey: QUEUE_KEY });
    },
  });

  const submit = () => {
    const key = sanctionDraftError({ reason: reason.trim(), expiresAt: null }, Date.now());
    setFormError(key ? t(key) : null);
    if (key === null) issue.mutate();
  };

  return (
    <div className="flex flex-col gap-2 border-t border-black/10 pt-2">
      <h3 className="text-sm font-medium">{t("communityMod.sanction.title")}</h3>
      <label className="flex flex-col text-sm">
        {t("communityMod.sanction.kind")}
        <select aria-label={t("communityMod.sanction.kind")} value={kind} onChange={(e) => setKind(e.target.value as (typeof RESTRICTION_KINDS)[number])} className="rounded bg-black/[0.05] p-2">
          {RESTRICTION_KINDS.map((k) => (
            <option key={k} value={k}>
              {t(`trust.sanctionKind.${k}`)}
            </option>
          ))}
        </select>
      </label>
      <TextArea label={t("communityMod.sanction.reason")} value={reason} onChange={(e) => setReason(e.target.value)} />
      {formError ? <p className="text-sm text-dim">{formError}</p> : null}
      {issue.isError ? <Failed message={errorMessage(issue.error)} retryLabel={t("c.retry")} onRetry={() => issue.reset()} /> : null}
      <Button variant="danger" disabled={issue.isPending} onClick={submit}>
        {t("communityMod.sanction.submit")}
      </Button>
    </div>
  );
}
