import { ApiError } from "../api/client";
import type { ReturnView } from "../api/sellerOps";

/** CarrierCode enum of the returns API (integration.carrier.api.CarrierCode), offered as a pick list. */
export const EXCHANGE_CARRIERS = ["CJ_LOGISTICS", "HANJIN", "LOTTE", "EPOST", "LOGEN", "KDEXP", "DAESIN", "ILYANG"] as const;
export type ExchangeCarrier = (typeof EXCHANGE_CARRIERS)[number];

/** Mirrors ExchangeShipmentRequest.trackingNo in openapi.yaml. */
const TRACKING = /^[A-Za-z0-9-]{4,40}$/;

export interface ExchangeShipmentDraft {
  carrierCode: string;
  trackingNo: string;
}

/** S-29: the replacement ships once an exchange passed inspection, and only once. */
export const canShipExchange = (
  r: Pick<ReturnView, "kind" | "status" | "replacementLineId" | "exchangeShippedAt">,
): boolean => r.kind === "EXCHANGE" && r.status === "COMPLETED" && r.replacementLineId !== null && r.exchangeShippedAt === null;

const isCarrier = (code: string): code is ExchangeCarrier => (EXCHANGE_CARRIERS as readonly string[]).includes(code);

/** Returns an i18n key per invalid field; empty object when the draft can be sent. */
export function validateExchangeShipment(d: ExchangeShipmentDraft): Partial<Record<keyof ExchangeShipmentDraft, string>> {
  const errors: Partial<Record<keyof ExchangeShipmentDraft, string>> = {};
  if (!isCarrier(d.carrierCode)) errors.carrierCode = "sellerExchange.carrierRequired";
  if (!TRACKING.test(d.trackingNo.trim())) errors.trackingNo = "sellerExchange.trackingInvalid";
  return errors;
}

/** i18n key for a failed send: a reused waybill gets its own message, anything else the generic one. */
export function exchangeErrorKey(error: unknown): string {
  return error instanceof ApiError && error.code === "WAYBILL_IN_USE" ? "sellerExchange.waybillInUse" : "sellerOps.errors.actionFailed";
}
