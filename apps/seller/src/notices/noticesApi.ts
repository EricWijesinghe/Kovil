import { sellerRequest } from "../api";
import type { SellerSession } from "../session";

/** Mirrors seller/api/SellerNoticeDtos.FeeChangeNotice. Rates are basis points (300 = 3%). */
export interface FeeChangeNotice {
  readonly categoryId: number | null;
  readonly rateBp: number;
  readonly pgPassThroughBp: number;
  readonly effectiveFrom: string;
}

/** Mirrors seller/api/SellerNoticeDtos.WarningItem. */
export interface WarningItem {
  readonly id: string;
  readonly reason: string;
  readonly status: "ACTIVE" | "LIFTED";
  readonly createdAt: string;
}

/** Mirrors seller/api/SellerNoticeDtos.SellerNotices (GET /v1/seller/notices). */
export interface SellerNotices {
  readonly feeChanges: readonly FeeChangeNotice[];
  readonly warnings: readonly WarningItem[];
  readonly warningCount: number;
  readonly exposureBlockThreshold: number;
}

export const getSellerNotices = (session: SellerSession): Promise<SellerNotices> =>
  sellerRequest<SellerNotices>(session, "/v1/seller/notices");
