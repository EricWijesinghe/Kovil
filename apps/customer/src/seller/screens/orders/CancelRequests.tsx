import { Button, Empty, Field, GlassCard, Txt, color } from "@kovil/ui";
import { useEffect, useState } from "react";
import {
  approveSellerCancelRequest,
  listSellerCancelRequests,
  rejectSellerCancelRequest,
  type CancelRequest,
} from "../../../api/sellerCancel";
import { USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import type { ShipmentDraft } from "../../shipment";
import { validateRejectProof } from "../../soldOutCancel";

const REASON_KEYS: Record<string, string> = { CHANGED_MIND: "sellerOps.cancelRequests.reasons.CHANGED_MIND" };

/** Unknown buyer reason codes show as they were sent. */
const reasonLabel = (code: string, t: (key: string) => string): string => {
  const key = REASON_KEYS[code];
  return key ? t(key) : code;
};

/** S-24: buyer cancel requests. Approve refunds; reject needs proof of shipment (carrier and tracking). */
export function CancelRequests() {
  const { t } = useT();
  const { token } = useSession();
  const [items, setItems] = useState<CancelRequest[] | null>(null);
  const [failed, setFailed] = useState(false);

  const load = () => {
    if (!token || USE_MOCK) {
      setItems([]);
      return;
    }
    listSellerCancelRequests(token).then(setItems).catch(() => setFailed(true));
  };
  useEffect(load, [token]);

  if (failed) return <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt>;
  if (items === null) return null;
  return (
    <>
      <Txt variant="title">{t("sellerOps.cancelRequests.title")}</Txt>
      {items.length === 0 ? <Empty icon="orders" text={t("sellerOps.cancelRequests.empty")} /> : null}
      {items.map((request) => (
        <CancelRequestCard key={request.id} request={request} onChanged={load} />
      ))}
    </>
  );
}

function CancelRequestCard({ request, onChanged }: { request: CancelRequest; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [rejecting, setRejecting] = useState(false);
  const [draft, setDraft] = useState<ShipmentDraft>({ carrierCode: "", trackingNo: "" });
  const [errors, setErrors] = useState<Partial<Record<keyof ShipmentDraft, string>>>({});
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const shipped = request.order.shipment !== null;

  const run = async (action: () => Promise<unknown>) => {
    setBusy(true);
    setFailed(false);
    try {
      await action();
      onChanged();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  const approve = () => token && void run(() => approveSellerCancelRequest(token, request.id));

  const reject = () => {
    const problems = validateRejectProof(draft);
    setErrors(problems);
    if (Object.keys(problems).length > 0 || !token) return;
    void run(() => rejectSellerCancelRequest(token, request.id, { carrierCode: draft.carrierCode.trim(), trackingNo: draft.trackingNo.trim() }));
  };

  return (
    <GlassCard>
      <Txt>{request.order.items.map((i) => `${i.productTitle} · ${i.size} / ${i.color} × ${i.qty}`).join(", ")}</Txt>
      <Txt variant="caption">{t("sellerOps.cancelRequests.reasonLabel")}: {reasonLabel(request.reasonCode, t)}</Txt>
      <Button label={t("sellerOps.cancelRequests.approve")} busy={busy} onPress={approve} />
      {rejecting ? (
        <>
          <Txt variant="caption">{t("sellerOps.cancelRequests.rejectHelp")}</Txt>
          <Field label={t("order.carrier")} value={draft.carrierCode} autoCapitalize="none"
            error={errors.carrierCode ? t(errors.carrierCode) : undefined}
            onChangeText={(carrierCode) => setDraft({ ...draft, carrierCode })} />
          <Field label={t("order.trackingNo")} value={draft.trackingNo} autoCapitalize="characters"
            error={errors.trackingNo ? t(errors.trackingNo) : undefined}
            onChangeText={(trackingNo) => setDraft({ ...draft, trackingNo })} />
          <Button label={t("sellerOps.cancelRequests.rejectConfirm")} kind="glass" busy={busy} onPress={reject} />
        </>
      ) : (
        <Button label={t("sellerOps.cancelRequests.reject")} kind="glass" disabled={!shipped} onPress={() => setRejecting(true)} />
      )}
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </GlassCard>
  );
}
