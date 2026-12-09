import { useState } from "react";
import { Link, useNavigate } from "@tanstack/react-router";
import { actionErrorKey, canInspect, canReject, canConfirmArrival, canSchedulePickup, isValidRejectReason, isValidTrackingNo } from "../../claimRules";
import { inspectReturn, receiveReturn, rejectReturn, schedulePickup, type CarrierCode, type SellerReturn } from "../../returnsApi";
import { useT } from "../../i18n";
import type { SellerSession } from "../../session";
import { Button } from "../../ui/Button";
import { Field, TextInput } from "../../ui/Field";
import { useClaimAction } from "./queries";

export const CARRIER_CODES: readonly CarrierCode[] = ["CJ_LOGISTICS", "HANJIN", "LOTTE", "EPOST", "LOGEN", "KDEXP", "DAESIN", "ILYANG"];

const TEXTAREA = "w-full resize-none rounded-[10px] border border-[#dddddd] bg-canvas p-2.5 text-sm";

interface StepProps {
  readonly session: SellerSession;
  readonly threadId: string;
  readonly claim: SellerReturn;
}

/** Claim reason is required: the server rejects a blank reason (ReturnDtos.RejectRequest). */
export function RejectForm({ session, threadId, claim }: StepProps) {
  const { t } = useT();
  const navigate = useNavigate();
  const [reason, setReason] = useState("");
  const [touched, setTouched] = useState(false);
  const reject = useClaimAction(() => rejectReturn(session, claim.id, reason.trim()));
  const valid = isValidRejectReason(reason);

  if (!canReject(claim.status)) return <StatusNote status={claim.status} threadId={threadId} />;

  return (
    <form
      className="flex flex-col gap-2"
      onSubmit={(e) => {
        e.preventDefault();
        setTouched(true);
        if (valid) reject.mutate(undefined, { onSuccess: () => void navigate({ to: "/chat/$threadId/claim", params: { threadId } }) });
      }}
    >
      <h3 className="m-0 text-[15px] font-bold">{t("claim.reject.title")}</h3>
      <Field label={t("claim.reject.reasonLabel")} error={touched && !valid ? t("claim.reject.reasonRequired") : undefined} hint={t("claim.reject.hint")}>
        <textarea
          value={reason}
          maxLength={500}
          rows={4}
          onChange={(e) => setReason(e.target.value)}
          placeholder={t("claim.reject.placeholder")}
          aria-invalid={touched && !valid}
          className={TEXTAREA}
        />
      </Field>
      <p className="m-0 rounded-[10px] bg-[#f4f4f5] p-3 text-xs text-[#555]">{t("claim.reject.helpNotice")}</p>
      {reject.isError && (
        <p role="alert" className="text-xs text-red-600">
          {t(actionErrorKey(reject.error))}
        </p>
      )}
      <div className="flex gap-2">
        <Button variant="outline" className="flex-1" onClick={() => void navigate({ to: "/chat/$threadId/claim", params: { threadId } })}>
          {t("claim.cancel")}
        </Button>
        <Button type="submit" className="flex-1" disabled={reject.isPending}>
          {t("claim.reject.submit")}
        </Button>
      </div>
    </form>
  );
}

/** Pickup (carrier + tracking) is entered once the claim is APPROVED; afterwards it is shown read-only. */
export function PickupStep({ session, threadId, claim }: StepProps) {
  if (canSchedulePickup(claim.status)) return <PickupForm session={session} threadId={threadId} claim={claim} />;
  if (claim.status === "PICKUP_SCHEDULED" || claim.status === "RECEIVED") {
    return <PickupInfo claim={claim} threadId={threadId} />;
  }
  return <StatusNote status={claim.status} threadId={threadId} />;
}

function PickupForm({ session, threadId, claim }: StepProps) {
  const { t } = useT();
  const [carrier, setCarrier] = useState<CarrierCode>("CJ_LOGISTICS");
  const [trackingNo, setTrackingNo] = useState("");
  const [touched, setTouched] = useState(false);
  const submit = useClaimAction(() => schedulePickup(session, claim.id, carrier, trackingNo.trim()));
  const valid = isValidTrackingNo(trackingNo);

  return (
    <form
      className="flex flex-col gap-2"
      onSubmit={(e) => {
        e.preventDefault();
        setTouched(true);
        if (valid) submit.mutate(undefined);
      }}
    >
      <h3 className="m-0 text-[15px] font-bold">{t("claim.approve.title")}</h3>
      <p className="m-0 text-xs text-[#777]">{t("claim.approve.notice")}</p>
      <Field label={t("claim.approve.carrier")}>
        <select value={carrier} onChange={(e) => setCarrier(e.target.value as CarrierCode)} className="h-10 w-full rounded-[10px] border border-[#dddddd] bg-canvas px-2 text-sm">
          {CARRIER_CODES.map((code) => (
            <option key={code} value={code}>
              {t(`claim.carrier.${code}`)}
            </option>
          ))}
        </select>
      </Field>
      <Field label={t("claim.approve.tracking")} error={touched && !valid ? t("claim.approve.trackingInvalid") : undefined}>
        <TextInput value={trackingNo} onChange={(e) => setTrackingNo(e.target.value)} invalid={touched && !valid} maxLength={40} />
      </Field>
      {submit.isError && (
        <p role="alert" className="text-xs text-red-600">
          {t(actionErrorKey(submit.error))}
        </p>
      )}
      <Button type="submit" size="block" disabled={submit.isPending}>
        {t("claim.approve.submit")}
      </Button>
      <Link to="/chat/$threadId/claim" params={{ threadId }} className="self-center text-xs text-[#777] underline">
        {t("claim.backToSummary")}
      </Link>
    </form>
  );
}

function PickupInfo({ claim, threadId }: { readonly claim: SellerReturn; readonly threadId: string }) {
  const { t } = useT();
  return (
    <div className="flex flex-col gap-2 text-sm">
      <h3 className="m-0 text-[15px] font-bold">{t("claim.approve.title")}</h3>
      <p className="m-0">
        {claim.pickupCarrier !== null ? t(`claim.carrier.${claim.pickupCarrier}`) : "—"} · {claim.pickupTrackingNo ?? "—"}
      </p>
      {canConfirmArrival(claim.status) && (
        <Link to="/chat/$threadId/claim/confirm" params={{ threadId }} className="font-bold underline">
          {t("claim.nextStep")}
        </Link>
      )}
    </div>
  );
}

/** Arrival and inspection. Passed inspection completes the claim: refund (RETURN) or replacement line (EXCHANGE). */
export function ArrivalStep({ session, threadId, claim }: StepProps) {
  if (canConfirmArrival(claim.status)) return <ArrivalConfirm session={session} claim={claim} />;
  if (canInspect(claim.status)) return <InspectForm session={session} threadId={threadId} claim={claim} />;
  if (claim.status === "COMPLETED" || claim.status === "INSPECTION_FAILED") {
    return <Outcome claim={claim} threadId={threadId} />;
  }
  return <StatusNote status={claim.status} threadId={threadId} />;
}

function ArrivalConfirm({ session, claim }: { readonly session: SellerSession; readonly claim: SellerReturn }) {
  const { t } = useT();
  const receive = useClaimAction(() => receiveReturn(session, claim.id));
  return (
    <div className="flex flex-col gap-2">
      <h3 className="m-0 text-[15px] font-bold">{t("claim.confirm.title")}</h3>
      <p className="m-0 text-xs text-[#777]">{t("claim.confirm.arrivalNotice")}</p>
      <Button size="block" disabled={receive.isPending} onClick={() => receive.mutate(undefined)}>
        {t("claim.confirm.arrived")}
      </Button>
      {receive.isError && (
        <p role="alert" className="text-xs text-red-600">
          {t(actionErrorKey(receive.error))}
        </p>
      )}
    </div>
  );
}

function InspectForm({ session, threadId, claim }: StepProps) {
  const { t } = useT();
  const [note, setNote] = useState("");
  const pass = useClaimAction(() => inspectReturn(session, claim.id, true, undefined));
  const fail = useClaimAction(() => inspectReturn(session, claim.id, false, note.trim() || undefined));
  const busy = pass.isPending || fail.isPending;
  const error = pass.error ?? fail.error;
  const outcome = claim.kind === "EXCHANGE" ? "claim.confirm.passExchange" : "claim.confirm.passReturn";

  return (
    <div className="flex flex-col gap-2">
      <h3 className="m-0 text-[15px] font-bold">{t("claim.confirm.title")}</h3>
      <p className="m-0 text-xs text-[#777]">{t(outcome)}</p>
      <Button size="block" disabled={busy} onClick={() => pass.mutate(undefined)}>
        {t("claim.confirm.pass")}
      </Button>
      <Field label={t("claim.confirm.failNote")}>
        <textarea value={note} maxLength={500} rows={3} onChange={(e) => setNote(e.target.value)} className={TEXTAREA} />
      </Field>
      <Button variant="outline" size="block" disabled={busy} onClick={() => fail.mutate(undefined)}>
        {t("claim.confirm.fail")}
      </Button>
      {error !== null && (
        <p role="alert" className="text-xs text-red-600">
          {t(actionErrorKey(error))}
        </p>
      )}
      <Link to="/chat/$threadId/claim" params={{ threadId }} className="self-center text-xs text-[#777] underline">
        {t("claim.backToSummary")}
      </Link>
    </div>
  );
}

function Outcome({ claim, threadId }: { readonly claim: SellerReturn; readonly threadId: string }) {
  const { t } = useT();
  const text =
    claim.status === "COMPLETED" && claim.kind === "EXCHANGE"
      ? t("claim.outcome.exchange")
      : claim.status === "COMPLETED" && claim.refundAmountKrw !== null
        ? t("claim.outcome.refund", { amount: claim.refundAmountKrw.toLocaleString("ko-KR") })
        : t(`claim.status.${claim.status}`);
  return (
    <div className="flex flex-col gap-2 text-sm">
      <p className="m-0">{text}</p>
      <Link to="/chat/$threadId/claim" params={{ threadId }} className="text-xs text-[#777] underline">
        {t("claim.backToSummary")}
      </Link>
    </div>
  );
}

/** Read-only state for a claim that is not at this step: says where it is and links to the summary. */
function StatusNote({ status, threadId }: { readonly status: SellerReturn["status"]; readonly threadId: string }) {
  const { t } = useT();
  return (
    <div className="flex flex-col gap-2 text-sm">
      <p className="m-0">{t(`claim.status.${status}`)}</p>
      <Link to="/chat/$threadId/claim" params={{ threadId }} className="text-xs text-[#777] underline">
        {t("claim.backToSummary")}
      </Link>
    </div>
  );
}
