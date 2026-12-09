import { apiRequest } from "../../api/client";
import { listMySellerOrders } from "../../api/commerce";
import type { CursorPage, SellerOrder } from "../../api/commerceTypes";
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

export const getSellerKpis = (token: string, from: string, to: string): Promise<SellerKpis> =>
  apiRequest<SellerKpis>(`/v1/seller/analytics/kpis?from=${from}&to=${to}`, { token });

export const getShipQueueOrders = (token: string): Promise<SellerOrder[]> =>
  listMySellerOrders(token).then((page: CursorPage<SellerOrder>) => page.items);

export const getLowStockProducts = (token: string): Promise<Pick<Product, "id" | "title" | "variants">[]> =>
  listMyProducts(token);

export const getPayouts = (token: string): Promise<Payout[]> => listMyPayouts(token);

/** Unanswered questions, first page only. Count is a lower bound when `nextCursor` is set. */
export const getUnansweredQuestions = (token: string): Promise<{ items: QuestionView[]; hasMore: boolean }> =>
  listSellerQuestions(token, true).then((page) => ({ items: page.items, hasMore: page.nextCursor !== null }));
