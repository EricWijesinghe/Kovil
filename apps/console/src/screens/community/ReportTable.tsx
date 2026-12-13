import { useState, type MouseEvent } from "react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { communityApi, REPORTS_KEY } from "./communityApi";
import type { CommunityRestrictionKind, ReportedPost } from "../../api/community";
import { errorMessage } from "../../api/errors";
import { ReasonModal } from "../../ui/ReasonModal";
import { Button } from "../../ui/primitives";
import { t } from "../../i18n/useT";
import { maskMemberId, shortDate } from "./communityRules";

type Pending =
  | { kind: "delete"; post: ReportedPost }
  | { kind: "sanction"; sanction: CommunityRestrictionKind; post: ReportedPost };

const SMALL = "h-8 px-3 text-xs";
const DASH = "—";

/** Reported or hidden posts. Row click selects the author for the sanction bar. */
export function ReportTable({ rows, canSanction }: { rows: ReportedPost[]; canSanction: boolean }) {
  const qc = useQueryClient();
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [pending, setPending] = useState<Pending | null>(null);
  const act = useMutation({
    mutationFn: (job: () => Promise<unknown>) => job(),
    onSuccess: () => qc.invalidateQueries({ queryKey: REPORTS_KEY }),
  });
  const busy = act.isPending;
  const selected = rows.find((r) => r.postId === selectedId) ?? null;
  const run = (job: () => Promise<unknown>) => act.mutate(job);
  return (
    <div className="flex flex-col">
      {act.isError ? (
        <p role="alert" className="px-4 pt-3 text-sm text-danger">
          {errorMessage(act.error)}
        </p>
      ) : null}
      <div className="overflow-x-auto">
        <table className="w-full text-sm">
          <thead className="text-left text-dim">
            <tr>
              {[
                "cmod.col.createdAt",
                "cmod.col.body",
                "cmod.col.author",
                "cmod.col.reason",
                "cmod.col.reports",
                "cmod.col.points",
                "",
              ].map((k) => (
                <th key={k} className="px-4 py-2.5 font-medium">
                  {k ? t(k) : null}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.map((post) => (
              <tr
                key={post.postId}
                aria-selected={post.postId === selectedId}
                onClick={() => setSelectedId(post.postId)}
                className={`cursor-pointer border-t border-hairline ${post.postId === selectedId ? "bg-black/[0.04]" : ""}`}
              >
                <td className="px-4 py-3 tabular-nums text-dim">{shortDate(post.createdAt)}</td>
                <td className="max-w-xs truncate px-4 py-3 text-ink">
                  {t(`cmod.kind.${post.kind}`)} · {post.bodyPreview}
                </td>
                <td className="px-4 py-3 text-ink">
                  {maskMemberId(post.authorId)} · {DASH}
                </td>
                <td className="px-4 py-3 text-dim">{DASH}</td>
                <td className="px-4 py-3 text-ink">
                  {post.reportCount}
                  {post.status === "HIDDEN" ? (
                    <span className="text-dim"> · {t("cmod.autoHidden")}</span>
                  ) : null}
                </td>
                <td className="px-4 py-3 text-dim">{DASH}</td>
                <td className="px-4 py-3">
                  <RowActions
                    post={post}
                    busy={busy}
                    onRestore={() => run(() => communityApi.restore(post.postId))}
                    onKeep={() => run(() => communityApi.keep(post.postId))}
                    onHide={() => run(() => communityApi.hide(post.postId))}
                    onDelete={() => setPending({ kind: "delete", post })}
                  />
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {canSanction ? (
        <div className="flex flex-wrap gap-2 border-t border-hairline p-4">
          <Button
            variant="ghost"
            disabled={busy || !selected}
            onClick={() =>
              selected && setPending({ kind: "sanction", sanction: "POSTING_RESTRICTED", post: selected })
            }
          >
            {t("cmod.restrict7")}
          </Button>
          <Button
            variant="danger"
            disabled={busy || !selected}
            onClick={() =>
              selected && setPending({ kind: "sanction", sanction: "SUSPENDED", post: selected })
            }
          >
            {t("cmod.suspend")}
          </Button>
        </div>
      ) : null}
      {pending ? (
        <PendingModal
          pending={pending}
          onClose={() => setPending(null)}
          onConfirm={(reason) => {
            const current = pending;
            setPending(null);
            if (current.kind === "delete") run(() => communityApi.remove(current.post.postId, reason));
            else run(() => communityApi.restrict(current.post.authorId, current.sanction, reason));
          }}
        />
      ) : null}
    </div>
  );
}

function RowActions({
  post,
  busy,
  onRestore,
  onKeep,
  onHide,
  onDelete,
}: {
  post: ReportedPost;
  busy: boolean;
  onRestore: () => void;
  onKeep: () => void;
  onHide: () => void;
  onDelete: () => void;
}) {
  const stop = (fn: () => void) => (e: MouseEvent) => {
    e.stopPropagation();
    fn();
  };
  return (
    <div className="flex flex-wrap justify-end gap-2">
      {post.status === "HIDDEN" ? (
        <Button variant="ghost" className={SMALL} disabled={busy} onClick={stop(onRestore)}>
          {t("cmod.restore")}
        </Button>
      ) : (
        <>
          <Button variant="ghost" className={SMALL} disabled={busy} onClick={stop(onKeep)}>
            {t("cmod.keep")}
          </Button>
          <Button variant="ghost" className={SMALL} disabled={busy} onClick={stop(onHide)}>
            {t("cmod.hide")}
          </Button>
        </>
      )}
      <Button variant="danger" className={SMALL} disabled={busy} onClick={stop(onDelete)}>
        {t("cmod.deleteReclaim")}
      </Button>
    </div>
  );
}

function PendingModal({
  pending,
  onConfirm,
  onClose,
}: {
  pending: Pending;
  onConfirm: (reason: string) => void;
  onClose: () => void;
}) {
  if (pending.kind === "delete") {
    return (
      <ReasonModal
        title={t("cmod.deleteReason.title")}
        body={t("cmod.deleteReason.body")}
        confirmLabel={t("cmod.deleteReason.confirm")}
        onConfirm={onConfirm}
        onCancel={onClose}
      />
    );
  }
  return (
    <ReasonModal
      title={t(`cmod.sanction.${pending.sanction}.title`)}
      body={t(`cmod.sanction.${pending.sanction}.body`)}
      confirmLabel={t(`cmod.sanction.${pending.sanction}.confirm`)}
      onConfirm={onConfirm}
      onCancel={onClose}
    />
  );
}
