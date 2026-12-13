/** Review/OOTD points rule (improvement report 관-02): 5% of the paid amount, at most 1,000P. */
export const REVIEW_REWARD_RATE_PERCENT = 5;
export const REVIEW_REWARD_CAP = 1_000;

/** Most points one paid amount can earn through reviews and OOTD. */
export const reviewRewardMax = (paidKrw: number): number =>
  paidKrw <= 0 ? 0 : Math.min(REVIEW_REWARD_CAP, Math.floor((paidKrw * REVIEW_REWARD_RATE_PERCENT) / 100));
