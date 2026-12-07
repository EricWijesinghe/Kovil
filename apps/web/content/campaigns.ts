export type Campaign = {
  slug: string;
  title: string;
  partnerId: string;
  // Sandboxed creative served from the ads-usercontent origin (ADR-035); versioned, immutable after publish.
  creativeId: string;
  creativeVersion: number;
};

// Example partner campaign (HireVisa SIM card, ADR-036 partner campaigns).
export const CAMPAIGNS: Campaign[] = [
  {
    slug: "hirevisa-sim",
    title: "HireVisa SIM card",
    partnerId: "hirevisa",
    creativeId: "hirevisa-sim",
    creativeVersion: 1,
  },
];

export const findCampaign = (slug: string): Campaign | undefined => CAMPAIGNS.find((c) => c.slug === slug);
