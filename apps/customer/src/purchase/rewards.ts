/** Points a buyer can earn after confirming: review (text, photo) and OOTD. Mirrors the service plan (text 100P, photo 500P, OOTD 1,000P). */
export const CONFIRM_REWARDS = [
  { key: "text", points: 100 },
  { key: "photo", points: 500 },
  { key: "ootd", points: 1000 },
] as const;
