import type { DashboardKpis } from "../api/staff";
import { sectionAllowed, type Role, type SectionKey } from "../auth/policy";

/** Dashboard cards (prototype a-dash): exceptions only, each opens its list. `urgent` ones also raise push alerts. */
export interface QueueCard {
  key: "productsToday" | "delayedChats" | "helpClaims" | "tracking" | "reportedPosts" | "sellerApplications";
  section: SectionKey;
  route: string;
  count: number;
  tone: "plain" | "pink" | "amber";
  urgent: boolean;
}

export function queueCards(k: DashboardKpis, role: Role): QueueCard[] {
  const cards: QueueCard[] = [
    {
      key: "productsToday",
      section: "review",
      route: "/products",
      count: k.productsTouchedToday,
      tone: "plain",
      urgent: false,
    },
    {
      key: "delayedChats",
      section: "chatEscalations",
      route: "/chats",
      count: k.delayedReplyChats,
      tone: "pink",
      urgent: true,
    },
    {
      key: "helpClaims",
      section: "claims",
      route: "/claims",
      count: k.helpRequests,
      tone: "pink",
      urgent: true,
    },
    {
      key: "tracking",
      section: "orders",
      route: "/orders",
      count: k.trackingAnomalies,
      tone: "amber",
      urgent: false,
    },
    {
      key: "reportedPosts",
      section: "reports",
      route: "/reports",
      count: k.reportedPosts,
      tone: "plain",
      urgent: true,
    },
    {
      key: "sellerApplications",
      section: "sellerApplications",
      route: "/sellers",
      count: k.sellerApplications,
      tone: "plain",
      urgent: false,
    },
  ];
  return cards.filter((c) => sectionAllowed(role, c.section));
}

/** App badge: open urgent work the signed-in role can act on. */
export const urgentTotal = (cards: readonly QueueCard[]): number =>
  cards.filter((c) => c.urgent).reduce((n, c) => n + c.count, 0);
