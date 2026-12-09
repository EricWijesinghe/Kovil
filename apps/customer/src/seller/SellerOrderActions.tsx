import { Button, Chip, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import type { SellerOrder, SoldOutReason } from "../api/commerceTypes";
import { approveSellerCancelRequest, markSellerOrderSoldOut, rejectSellerCancelRequest } from "../api/sellerOrderActions";
import { useT } from "../i18n";
import { type ShipmentDraft, validateShipment } from "./shipment";
import { DEFAULT_SOLD_OUT_REASON, SOLD_OUT_REASONS, buyerCancelReasonKey } from "./orderActions";

/** Runs one seller action and refreshes the list; the parent owns busy and failure state. */
export type RunSellerAction = (action: () => Promise<unknown>) => void;

interface ActionProps {
  order: SellerOrder;
  token: string | undefined;
  busy: boolean;
  run: RunSellerAction;
}

/** Sold-out cancel (S-23): pick a reason, read the refund warning, then confirm. */
export function SoldOutAction({ order, token, busy, run }: ActionProps) {
  const { t } = useT();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState<SoldOutReason>(DEFAULT_SOLD_OUT_REASON);

  if (!open) return <Button label={t("sellerAction.soldOut.button")} kind="danger" onPress={() => setOpen(true)} />;
  return (
    <GlassCard>
      <Txt variant="caption" dim>{t("sellerAction.soldOut.reasonLabel")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {SOLD_OUT_REASONS.map((r) => (
          <Chip key={r} label={t(`sellerAction.soldOut.reasons.${r}`)} selected={r === reason} onPress={() => setReason(r)} />
        ))}
      </View>
      <Txt variant="caption" tone={color.danger}>{t("sellerAction.soldOut.warning")}</Txt>
      <Button label={t("sellerAction.soldOut.confirm")} kind="danger" busy={busy}
        onPress={() => token && run(() => markSellerOrderSoldOut(token, order.id, reason))} />
      <Button label={t("sellerAction.soldOut.close")} kind="glass" onPress={() => setOpen(false)} />
    </GlassCard>
  );
}

/** Buyer cancel request (S-24): approve refunds; reject needs the parcel's carrier and tracking number. */
export function CancelRequestPanel({ order, token, busy, run }: ActionProps) {
  const { t } = useT();
  const [rejecting, setRejecting] = useState(false);
  const [draft, setDraft] = useState<ShipmentDraft>({ carrierCode: "", trackingNo: "" });
  const [errors, setErrors] = useState<Partial<Record<keyof ShipmentDraft, string>>>({});
  const request = order.cancelRequest;
  if (!request) return null;

  const reject = () => {
    const problems = validateShipment(draft);
    setErrors(problems);
    if (Object.keys(problems).length > 0 || !token) return;
    void run(() => rejectSellerCancelRequest(token, order.id, { carrierCode: draft.carrierCode.trim(), trackingNo: draft.trackingNo.trim() }));
  };

  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("sellerAction.cancelRequest.title")}</Txt>
      <Txt variant="caption" dim>{t("sellerAction.cancelRequest.reasonLabel")}: {t(buyerCancelReasonKey(request.reasonCode))}</Txt>
      <Txt variant="caption" dim>{t("sellerAction.cancelRequest.requestedAt", { time: new Date(request.requestedAt).toLocaleString() })}</Txt>
      <Button label={t("sellerAction.cancelRequest.approve")} busy={busy && !rejecting}
        onPress={() => token && run(() => approveSellerCancelRequest(token, order.id))} />
      {rejecting ? (
        <>
          <Txt variant="caption" dim>{t("sellerAction.cancelRequest.rejectReason")}</Txt>
          <Field label={t("order.carrier")} value={draft.carrierCode} autoCapitalize="none"
            error={errors.carrierCode ? t(errors.carrierCode) : undefined}
            onChangeText={(carrierCode) => setDraft({ ...draft, carrierCode })} />
          <Field label={t("order.trackingNo")} value={draft.trackingNo} autoCapitalize="characters"
            error={errors.trackingNo ? t(errors.trackingNo) : undefined}
            onChangeText={(trackingNo) => setDraft({ ...draft, trackingNo })} />
          <Txt variant="caption" dim>{t("sellerAction.cancelRequest.rejectHelp")}</Txt>
          <Button label={t("sellerAction.cancelRequest.confirmReject")} kind="danger" busy={busy && rejecting} onPress={reject} />
        </>
      ) : (
        <Button label={t("sellerAction.cancelRequest.reject")} kind="glass" onPress={() => setRejecting(true)} />
      )}
    </GlassCard>
  );
}
