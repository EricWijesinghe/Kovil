import { sellerDownload, sellerRequest } from "../api";
import type { SellerSession } from "../session";

/** Mirrors analytics/api/AnalyticsDtos.SellerDay and SellerKpis (GET /v1/seller/analytics/kpis). */
export interface SalesDay {
  readonly day: string;
  readonly orders: number;
  readonly gmvKrw: number;
  readonly productViews: number;
  readonly addToCarts: number;
}

export interface SalesKpis {
  readonly from: string;
  readonly to: string;
  readonly orders: number;
  readonly gmvKrw: number;
  readonly productViews: number;
  readonly addToCarts: number;
  readonly conversionRate: number | null;
  readonly daily: readonly SalesDay[];
}

/** Mirrors settlement/api/SettlementDtos.SettlementLineView. Rates are basis points (300 = 3%). */
export interface SettlementLine {
  readonly sellerOrderId: string;
  readonly orderId: string;
  readonly createdAt: string;
  readonly status: string;
  readonly grossKrw: number;
  readonly commissionKrw: number;
  readonly pgFeeKrw: number;
  readonly payableKrw: number;
  readonly refundedPayableKrw: number;
  readonly commissionRateBp: number;
  readonly pgFeeRateBp: number;
  readonly sellerCouponDiscountKrw: number;
}

/** Mirrors SettlementDtos.SettlementStatementView. expectedKrw covers purchase-confirmed plus released; completedKrw is released only. */
export interface SettlementStatement {
  readonly from: string;
  readonly to: string;
  readonly expectedKrw: number;
  readonly completedKrw: number;
  readonly grossKrw: number;
  readonly commissionKrw: number;
  readonly pgFeeKrw: number;
  readonly lines: readonly SettlementLine[];
}

/** Mirrors SettlementDtos.BalanceView. */
export interface SellerBalance {
  readonly availableKrw: number;
  readonly reservedKrw: number;
  readonly pendingKrw: number;
  readonly paidOutKrw: number;
}

/** Mirrors SettlementDtos.PayoutView (only the fields the seller screen shows). */
export interface SellerPayout {
  readonly id: string;
  readonly amountKrw: number;
  readonly status: string;
  readonly proposedAt: string;
  readonly decidedAt: string | null;
}

const rangeQuery = (from: string, to: string): string => `from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`;

export const getSalesKpis = (session: SellerSession, from: string, to: string): Promise<SalesKpis> =>
  sellerRequest<SalesKpis>(session, `/v1/seller/analytics/kpis?${rangeQuery(from, to)}`);

export const getSettlementStatement = (session: SellerSession, from: string, to: string): Promise<SettlementStatement> =>
  sellerRequest<SettlementStatement>(session, `/v1/seller/settlements?${rangeQuery(from, to)}`);

export const getSellerBalance = (session: SellerSession): Promise<SellerBalance> =>
  sellerRequest<SellerBalance>(session, "/v1/seller/balance");

export const getSellerPayouts = (session: SellerSession): Promise<readonly SellerPayout[]> =>
  sellerRequest<readonly SellerPayout[]>(session, "/v1/seller/payouts");

export const downloadStatementCsv = (session: SellerSession, from: string, to: string): Promise<Blob> =>
  sellerDownload(session, `/v1/seller/settlements/statement.csv?${rangeQuery(from, to)}`);
