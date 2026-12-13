import { apiRequest } from "../../api/client";
import { parseSummary, type DashboardSummary } from "./todayModel";

/** Seller to-do counts. A body off the contract is an error, never zeros. */
export async function getDashboardSummary(token: string): Promise<DashboardSummary> {
  const summary = parseSummary(await apiRequest<unknown>("/v1/seller/dashboard/summary", { token }));
  if (summary === null) throw new Error("INVALID_DASHBOARD_SUMMARY");
  return summary;
}
