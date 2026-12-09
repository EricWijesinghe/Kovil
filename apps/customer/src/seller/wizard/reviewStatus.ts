import { ApiError } from "../../api/client";
import { getMySellerApplication, type ApplicationStatus } from "../../api/sellerMoney";

export type ReviewRecord = { status: ApplicationStatus | "NONE"; reviewNote: string | null };

/** 404 means nothing submitted yet, so it resolves as NONE instead of an error. Other failures still reject. */
export const fetchReview = (token: string): Promise<ReviewRecord> =>
  getMySellerApplication(token).catch((e: unknown) => {
    if (e instanceof ApiError && e.status === 404) return { status: "NONE", reviewNote: null };
    throw e;
  });
