import { apiRequest } from "../../api/client";
import { listMySellerOrders } from "../../api/commerce";
import type { CursorPage, SellerOrder } from "../../api/commerceTypes";
import { USE_MOCK } from "../../api/config";
import { listMyProducts } from "../../api/catalog";
import type { Product } from "../../api/types";
import { listMyPayouts, type Payout } from "../../api/sellerMoney";
import { listSellerQuestions } from "../qna/sellerQnaApi";
import type { QuestionView } from "../../api/qna";

// Mirrors openapi.yaml SellerKpis / SellerDay (analytics module).
export interface SellerDay {
  day: string;
  orders: number;
  gmvKrw: number;
  productViews: number;
  addToCarts: number;
}

export interface SellerKpis {
  from: string;
  to: string;
  orders: number;
  gmvKrw: number;
  productViews: number;
  addToCarts: number;
  conversionRate: number | null;
  daily: SellerDay[];
}

const EMPTY_KPIS = (from: string, to: string): SellerKpis => ({
  from, to, orders: 0, gmvKrw: 0, productViews: 0, addToCarts: 0, conversionRate: null, daily: [],
});

/** shortcut: mock mode returns zeroed KPIs and empty queues, mirroring the other seller screens. */
export const getSellerKpis = (token: string, from: string, to: string): Promise<SellerKpis> =>
  USE_MOCK
    ? Promise.resolve(EMPTY_KPIS(from, to))
    : apiRequest<SellerKpis>(`/v1/seller/analytics/kpis?from=${from}&to=${to}`, { token });

export const getShipQueueOrders = (token: string): Promise<SellerOrder[]> =>
  USE_MOCK
    ? Promise.resolve([])
    : listMySellerOrders(token).then((page: CursorPage<SellerOrder>) => page.items);

export const getLowStockProducts = (token: string): Promise<Pick<Product, "id" | "title" | "variants">[]> =>
  listMyProducts(token);

export const getPayouts = (token: string): Promise<Payout[]> => listMyPayouts(token);

/** Lifetime ad spend across the seller's own campaigns (GET /v1/seller/ads/campaigns, spentKrw per row). */
export const getAdSpendKrw = (token: string): Promise<number> =>
  USE_MOCK
    ? Promise.resolve(0)
    : apiRequest<{ spentKrw: number }[]>("/v1/seller/ads/campaigns", { token }).then((rows) =>
        rows.reduce((sum, c) => sum + c.spentKrw, 0),
      );

/** Unanswered questions, first page only. Count is a lower bound when `nextCursor` is set. */
export const getUnansweredQuestions = (token: string): Promise<{ items: QuestionView[]; hasMore: boolean }> =>
  listSellerQuestions(token, true).then((page) => ({ items: page.items, hasMore: page.nextCursor !== null }));
