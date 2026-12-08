import { getAdSpendKrw, getLowStockProducts, getPayouts, getSellerKpis, getShipQueueOrders, getUnansweredQuestions, type SellerKpis } from "./dashboardApi";
import { dailySeries, dayWindow, lowStockRows, payoutTotals, shipQueue, type LowStockRow, type RangeDays } from "./logic";
import type { KpiTotals } from "./KpiGrid";
import type { SellerOrder } from "../../api/commerceTypes";

export interface DashboardData {
  totals: KpiTotals;
  spark: { orders: number[]; gmv: number[] };
  orders: SellerOrder[];
  lowStock: LowStockRow[];
}

/** Seoul calendar day, the same zone the analytics module uses for its default window. */
export const seoulToday = (): string => new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Seoul" }).format(new Date());

/** Parallel reads of existing seller endpoints; one failure fails the whole dashboard (retry from UI). */
export async function loadDashboard(token: string, days: RangeDays): Promise<DashboardData> {
  const window = dayWindow(days, seoulToday());
  const [kpis, payouts, orders, products, questions, adSpendKrw] = await Promise.all([
    getSellerKpis(token, window.from, window.to),
    getPayouts(token),
    getShipQueueOrders(token),
    getLowStockProducts(token),
    getUnansweredQuestions(token),
    getAdSpendKrw(token),
  ]);
  return {
    totals: toTotals(kpis, payoutTotals(payouts), questions, adSpendKrw),
    spark: { orders: dailySeries(kpis.daily, window, (d) => d.orders), gmv: dailySeries(kpis.daily, window, (d) => d.gmvKrw) },
    orders: shipQueue(orders),
    lowStock: lowStockRows(products),
  };
}

function toTotals(
  kpis: SellerKpis,
  payouts: { pendingKrw: number; sentKrw: number },
  questions: { items: unknown[]; hasMore: boolean },
  adSpendKrw: number,
): KpiTotals {
  return {
    gmvKrw: kpis.gmvKrw,
    orders: kpis.orders,
    conversionRate: kpis.conversionRate,
    pendingPayoutKrw: payouts.pendingKrw,
    sentPayoutKrw: payouts.sentKrw,
    unansweredQuestions: questions.items.length,
    unansweredHasMore: questions.hasMore,
    adSpendKrw,
  };
}
