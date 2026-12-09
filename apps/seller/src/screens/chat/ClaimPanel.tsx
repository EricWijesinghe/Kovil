import { Link, useNavigate } from "@tanstack/react-router";
import { actionErrorKey, canApprove } from "../../claimRules";
import { approveReturn, type SellerReturn } from "../../returnsApi";
import { useT } from "../../i18n";
import type { SellerSession } from "../../session";
import { Button } from "../../ui/Button";
import { ArrivalStep, PickupStep, RejectForm } from "./ClaimForms";
import { useClaimAction } from "./queries";

export type ClaimStepMode = "claim" | "reject" | "approve" | "confirm";

type ClaimStepTo = "/chat/$threadId/claim" | "/chat/$threadId/claim/approve" | "/chat/$threadId/claim/confirm";

/** The claim step screen that matches a claim status (closed claims stay on the summary). */
export function claimStepTo(status: SellerReturn["status"]): ClaimStepTo {
  if (status === "APPROVED") return "/chat/$threadId/claim/approve";
  if (status === "PICKUP_SCHEDULED" || status === "RECEIVED") return "/chat/$threadId/claim/confirm";
  return "/chat/$threadId/claim";
}

/** Prototype `.pnl` side panel for claims: the step for the current mode, all driven by the claim status. */
export function ClaimPanel({
  session,
  threadId,
  mode,
  claim,
  returnsLoading,
}: {
  readonly session: SellerSession;
  readonly threadId: string;
  readonly mode: ClaimStepMode;
  readonly claim: SellerReturn | undefined;
  readonly returnsLoading: boolean;
}) {
  const { t } = useT();
  if (returnsLoading) return <p className="text-sm text-dim">{t("claim.loading")}</p>;
  if (claim === undefined) return <p className="text-sm text-dim">{t("claim.none")}</p>;

  if (mode === "reject") return <RejectForm session={session} threadId={threadId} claim={claim} />;
  if (mode === "approve") return <PickupStep session={session} threadId={threadId} claim={claim} />;
  if (mode === "confirm") return <ArrivalStep session={session} threadId={threadId} claim={claim} />;
  return <ClaimDecision session={session} threadId={threadId} claim={claim} />;
}

/** Approve or reject while the claim is REQUESTED; otherwise a link to the step the claim is at. */
function ClaimDecision({ session, threadId, claim }: { readonly session: SellerSession; readonly threadId: string; readonly claim: SellerReturn }) {
  const { t } = useT();
  const navigate = useNavigate();
  const approve = useClaimAction(() => approveReturn(session, claim.id));

  if (!canApprove(claim.status)) {
    return (
      <div className="flex flex-col gap-3">
        <p className="text-sm">{t(`claim.status.${claim.status}`)}</p>
        {claimStepTo(claim.status) !== "/chat/$threadId/claim" && (
          <Link to={claimStepTo(claim.status)} params={{ threadId }} className="text-sm font-bold underline">
            {t("claim.nextStep")}
          </Link>
        )}
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-2">
      <Button
        size="block"
        disabled={approve.isPending}
        onClick={() => approve.mutate(undefined, { onSuccess: () => void navigate({ to: "/chat/$threadId/claim/approve", params: { threadId } }) })}
      >
        {t("claim.btn.approve")}
      </Button>
      <Button variant="outline" size="block" onClick={() => void navigate({ to: "/chat/$threadId/claim/reject", params: { threadId } })}>
        {t("claim.btn.reject")}
      </Button>
      <p className="text-xs text-[#777]">{t("claim.approveNotice")}</p>
      {approve.isError && (
        <p role="alert" className="text-xs text-red-600">
          {t(actionErrorKey(approve.error))}
        </p>
      )}
    </div>
  );
}
