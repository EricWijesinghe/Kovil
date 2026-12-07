import { analyticsAllowed, CONSENT_KEY } from "./consent";

export type ConversionEvent =
  | "view_product"
  | "view_category"
  | "campaign_impression"
  | "campaign_click";

export type EventProps = Record<string, string | number>;

// PII-free by contract: props carry ids and counts only.
// shortcut: stub transport, wire to first-party pixel endpoint (ADR-036 Tracking) when the analytics module lands
export function trackEvent(event: ConversionEvent, props: EventProps = {}): boolean {
  if (typeof window === "undefined") return false;
  if (!analyticsAllowed(window.localStorage.getItem(CONSENT_KEY))) return false;
  window.dispatchEvent(new CustomEvent("kovil:event", { detail: { event, props } }));
  return true;
}
