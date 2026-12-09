import { GlassCard, Txt } from "@kovil/ui";
import type { CancelRequest } from "../api/commerceTypes";
import { useT } from "../i18n";
import { formatWhen } from "./status";

/** C-47 status: pending request with both seller outcomes, or the seller's answer. Renders nothing when never asked. */
export function CancelRequestStatus({ request }: { request: CancelRequest }) {
  const { t } = useT();
  if (request.status === "NONE") return null;
  if (request.status === "REQUESTED") {
    return (
      <GlassCard>
        <Txt variant="bodyLg">{t("order.cancelRequest.title")}</Txt>
        <Txt variant="caption" dim>{t("order.cancelRequest.sentAt", { time: formatWhen(request.requestedAt) })}</Txt>
        <Txt variant="caption" dim>{t("order.cancelRequest.reviewing")}</Txt>
        <Txt variant="caption" dim>{t("order.cancelRequest.ifApproved")}</Txt>
        <Txt variant="caption" dim>{t("order.cancelRequest.ifShipped")}</Txt>
      </GlassCard>
    );
  }
  const message = request.status === "APPROVED"
    ? "order.cancelRequest.approved"
    : request.responseReason === "ALREADY_SHIPPED"
      ? "order.cancelRequest.shippedFirst"
      : "order.cancelRequest.rejected";
  return (
    <GlassCard>
      <Txt variant="bodyLg">{t("order.cancelRequest.title")}</Txt>
      <Txt variant="caption" dim>{t(message)}</Txt>
    </GlassCard>
  );
}
