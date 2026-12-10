import { useQuery } from "@tanstack/react-query";
import { getSellerDashboardSummary } from "./api";
import { useAuth } from "./auth";

/** Shared by the to-do screen and the sidebar badges: one cached request per seller. */
export function useDashboardSummary() {
  const { session } = useAuth();
  return useQuery({
    queryKey: ["seller", "dashboard", "summary", session?.me.id],
    queryFn: () => getSellerDashboardSummary(session!),
    enabled: session !== null,
  });
}
