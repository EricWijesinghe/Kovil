export type Campaign = {
  slug: string;
  title: string;
  partnerId: string;
  // Sandboxed creative served from the ads-usercontent origin (ADR-035); versioned, immutable after publish.
  creativeId: string;
  creativeVersion: number;
  // Template metadata: frame height in px (ADR-035 rev.1). Set here, not by the creative.
  frameHeight: number;
};

// Example partner campaign (HireVisa SIM card, ADR-036 partner campaigns).
export const CAMPAIGNS: Campaign[] = [
  {
    slug: "hirevisa-sim",
    title: "HireVisa SIM card",
    partnerId: "hirevisa",
    creativeId: "hirevisa-sim",
    creativeVersion: 1,
    frameHeight: 360,
  },
];

export const findCampaign = (slug: string): Campaign | undefined => CAMPAIGNS.find((c) => c.slug === slug);
