import { space, Txt } from "@kovil/ui";
import type { UseMutationResult } from "@tanstack/react-query";
import { useState, type ReactNode } from "react";
import { View } from "react-native";
import { TAKEDOWN_REASONS, type TakedownReason } from "../api/ops";
import type { ReportedPost, ReviewReport, TrustReport } from "../api/trust";
import { useAction } from "../hooks";
import { useT } from "../i18n";
import { qk } from "../queryKeys";
import type { ProductReportGroup } from "../rules/reports";
import { runAll } from "../rules/settle";
import { validReason } from "../rules/forms";
import { kstStamp } from "../rules/time";
import { trustApi } from "../services";
import { ConfirmSheet } from "../ui/ConfirmSheet";
import { AButton, Panel, Status, Warn } from "../ui/Kit";
import { ErrorBox } from "../ui/States";

function Actions({
  children,
  errors,
}: {
  children: ReactNode;
  errors: UseMutationResult<unknown, Error, never>[];
}) {
  const failed = errors.find((m) => m.isError);
  return (
    <>
      {failed ? <ErrorBox error={failed.error} /> : null}
      <View style={{ flexDirection: "row", gap: space.sm }}>{children}</View>
    </>
  );
}

const half = (node: ReactNode) => <View style={{ flex: 1 }}>{node}</View>;

/** A-07: Keep dismisses every open report on the product; Delete takes it down with a coded reason and closes them. */
export function ProductGroup({ g }: { g: ProductReportGroup }) {
  const { t } = useT();
  const [deleting, setDeleting] = useState(false);
  const refresh = [qk.trustReports, qk.dashboard, qk.product(g.targetPublicId), qk.reviewAll];
  const keep = useAction(
    () => runAll(g.reportIds, (id) => trustApi.decideTrustReport(id, { decision: "DISMISS" })),
    refresh,
  );
  const remove = useAction(
    (takedownReason: TakedownReason, reason: string) =>
      runAll(g.reportIds, (id) =>
        trustApi.decideTrustReport(id, {
          decision: "ACTION",
          kind: "LISTING_REMOVAL",
          reason,
          takedownReason,
        }),
      ),
    refresh,
  );
  return (
    <Panel>
      <Txt variant="title">{g.targetPublicId.slice(0, 8)}</Txt>
      <Txt
        variant="caption"
        dim
      >{`${kstStamp(g.firstReportedAt)} · ${t("reports.count", { n: g.reportIds.length })}`}</Txt>
      <Txt variant="caption">{g.reasons.map((r) => t(`reason.${r}`)).join(", ")}</Txt>
      <Actions errors={[keep, remove] as never}>
        {half(
          <AButton
            kind="o"
            small
            label={t("reports.keep")}
            busy={keep.isPending}
            onPress={() => keep.mutate([])}
          />,
        )}
        {half(<AButton kind="redO" small label={t("reports.delete")} onPress={() => setDeleting(true)} />)}
      </Actions>
      <ConfirmSheet<TakedownReason>
        visible={deleting}
        danger
        title={t("review.deleteTitle")}
        confirmLabel={t("review.delete")}
        onClose={() => setDeleting(false)}
        options={TAKEDOWN_REASONS.map((r) => ({ key: r, label: t(`takedown.${r}`) }))}
        valid={({ choice, text }) => choice !== "" && validReason(text)}
        onConfirm={async ({ choice, text }) => {
          if (choice !== "") await remove.mutateAsync([choice, text.trim()]);
        }}
      >
        <Warn text={t("review.deleteWarn")} />
      </ConfirmSheet>
    </Panel>
  );
}

export function UserReport({ r }: { r: TrustReport }) {
  const { t } = useT();
  const [open, setOpen] = useState(false);
  const refresh = [qk.trustReports];
  const dismiss = useAction(() => trustApi.decideTrustReport(r.id, { decision: "DISMISS" }), refresh);
  const suspend = useAction(
    (reason: string) =>
      trustApi.decideTrustReport(r.id, { decision: "ACTION", kind: "ACCOUNT_SUSPENSION", reason }),
    refresh,
  );
  return (
    <Panel>
      <Txt variant="title">{r.targetPublicId}</Txt>
      <Txt variant="caption" dim>{`${kstStamp(r.createdAt)} · ${t(`reason.${r.reason}`)}`}</Txt>
      <Actions errors={[dismiss] as never}>
        {half(
          <AButton
            kind="o"
            small
            label={t("reports.keep")}
            busy={dismiss.isPending}
            onPress={() => dismiss.mutate([])}
          />,
        )}
        {half(<AButton kind="red" small label={t("reports.suspend")} onPress={() => setOpen(true)} />)}
      </Actions>
      <ConfirmSheet
        visible={open}
        danger
        title={t("reports.suspendTitle")}
        confirmLabel={t("reports.suspend")}
        onClose={() => setOpen(false)}
        onConfirm={({ text }) => suspend.mutateAsync([text.trim()])}
      />
    </Panel>
  );
}

export function ReviewReportCard({ r }: { r: ReviewReport }) {
  const { t } = useT();
  const resolve = useAction(
    (action: "UPHOLD" | "DISMISS") => trustApi.resolveReviewReport(r.id, action),
    [qk.reviewReports],
  );
  return (
    <Panel>
      <Txt
        variant="caption"
        dim
      >{`${kstStamp(r.createdAt)} · ${t(`reason.${r.reason}`)} · ★${r.review.rating}`}</Txt>
      {r.review.title ? <Txt variant="bodyLg">{r.review.title}</Txt> : null}
      <Txt numberOfLines={4}>{r.review.body}</Txt>
      {r.detail ? (
        <Txt variant="caption" dim>
          {r.detail}
        </Txt>
      ) : null}
      <Actions errors={[resolve] as never}>
        {half(
          <AButton
            kind="o"
            small
            label={t("reports.keep")}
            busy={resolve.isPending}
            onPress={() => resolve.mutate(["DISMISS"])}
          />,
        )}
        {half(
          <AButton
            kind="redO"
            small
            label={t("reports.hide")}
            busy={resolve.isPending}
            onPress={() => resolve.mutate(["UPHOLD"])}
          />,
        )}
      </Actions>
    </Panel>
  );
}

export function PostCard({ p }: { p: ReportedPost }) {
  const { t, code } = useT();
  const [confirm, setConfirm] = useState(false);
  const refresh = [qk.postReports, qk.dashboard];
  const toggle = useAction(
    () => (p.status === "HIDDEN" ? trustApi.restorePost(p.postId) : trustApi.hidePost(p.postId)),
    refresh,
  );
  const remove = useAction(() => trustApi.deletePost(p.postId), refresh);
  return (
    <Panel>
      <Status label={code("post.status.", p.status)} tone={p.status === "HIDDEN" ? "amber" : "dark"} />
      <Txt numberOfLines={3}>{p.bodyPreview}</Txt>
      <Txt variant="caption" dim>
        {`${p.kind} · ${p.authorId} · ${t("reports.count", { n: p.reportCount })} · ${kstStamp(p.createdAt)}`}
      </Txt>
      <Actions errors={[toggle] as never}>
        {half(
          <AButton
            kind="o"
            small
            label={t(p.status === "HIDDEN" ? "reports.restore" : "reports.hide")}
            busy={toggle.isPending}
            onPress={() => toggle.mutate([])}
          />,
        )}
        {half(
          <AButton kind="red" small label={t("reports.deleteReclaim")} onPress={() => setConfirm(true)} />,
        )}
      </Actions>
      <ConfirmSheet
        visible={confirm}
        danger
        title={t("reports.deleteReclaim")}
        confirmLabel={t("reports.deleteReclaim")}
        textOptional
        onClose={() => setConfirm(false)}
        onConfirm={() => remove.mutateAsync([])}
      />
    </Panel>
  );
}
