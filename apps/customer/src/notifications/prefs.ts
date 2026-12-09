import type { Consent, NotificationPreferencesPatch, NotifyChannels } from "../api/commerceTypes";

export type Channel = "push" | "sms" | "email";
export const CHANNELS: readonly Channel[] = ["push", "sms", "email"];

/**
 * Notice version sent with the first marketing grant, before any consent record exists.
 * shortcut: no endpoint serves the current 광고성 notice version, replace with the served value when the contract exposes one.
 */
export const FALLBACK_MARKETING_VERSION = "1.0";

export type Topic = "chat" | "community";

/** Patch body for one topic switch; the other topic and the channel toggles are left unchanged on the server. */
export function topicPatch(topic: Topic, on: boolean): NotificationPreferencesPatch {
  return topic === "chat" ? { chatEnabled: on } : { communityEnabled: on };
}

/** Returns a new channel map with one channel changed; the input is not mutated. */
export function toggleChannel(channels: NotifyChannels, channel: Channel, on: boolean): NotifyChannels {
  return { ...channels, [channel]: on };
}

/** Most recent MARKETING consent record by grantedAt, or undefined when none exists. */
export function latestMarketingConsent(items: readonly Consent[]): Consent | undefined {
  return items
    .filter((c) => c.kind === "MARKETING")
    .reduce<Consent | undefined>((best, c) => (!best || Date.parse(c.grantedAt) > Date.parse(best.grantedAt) ? c : best), undefined);
}

/** Notice version to send with a marketing change: the version the user last saw, else the fallback. */
export function noticeVersion(items: readonly Consent[]): string {
  return latestMarketingConsent(items)?.version ?? FALLBACK_MARKETING_VERSION;
}

export type MarketingStamp = { kind: "granted" | "withdrawn"; at: string };

/** Timestamp to show under the marketing toggle: withdrawal time if withdrawn, else grant time. */
export function marketingStamp(consent: Consent | undefined): MarketingStamp | undefined {
  if (!consent) return undefined;
  return consent.withdrawnAt ? { kind: "withdrawn", at: consent.withdrawnAt } : { kind: "granted", at: consent.grantedAt };
}
