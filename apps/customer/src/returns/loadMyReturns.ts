import { listMyOrders } from "../api/commerce";
import { listMyOrderReturns, type ReturnView } from "../api/returns";

/**
 * Account-wide return list. shortcut: openapi has no GET /v1/returns list, so this fans out
 * over the first page of orders; add a list call when the contract exposes one.
 */
export async function loadMyReturns(token: string): Promise<ReturnView[]> {
  const page = await listMyOrders(token);
  const lists = await Promise.all(page.items.map((o) => listMyOrderReturns(token, o.id)));
  return lists.flat().sort((a, b) => b.requestedAt.localeCompare(a.requestedAt));
}
