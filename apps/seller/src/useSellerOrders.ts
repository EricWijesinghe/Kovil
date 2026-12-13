import { useInfiniteQuery, useQuery, useQueryClient } from "@tanstack/react-query";
import { listSellerCancelRequests, listSellerCarriers, listSellerOrders, type SellerOrder, type SellerOrderStatus } from "./api";
import { useAuth } from "./auth";

/** Cursor-paged order list for one status filter. Flattens loaded pages into one array. */
export function useSellerOrders(status: SellerOrderStatus) {
  const { session } = useAuth();
  const query = useInfiniteQuery({
    queryKey: ["seller", "orders", status, session?.me.id],
    queryFn: ({ pageParam }) => listSellerOrders(session!, { cursor: pageParam, status }),
    initialPageParam: undefined as string | undefined,
    getNextPageParam: (last) => last.nextCursor ?? undefined,
    enabled: session !== null,
  });
  const rows: readonly SellerOrder[] = query.data?.pages.flatMap((page) => page.items) ?? [];
  return { ...query, rows };
}

export function useSellerCancelRequests() {
  const { session } = useAuth();
  return useQuery({
    queryKey: ["seller", "cancel-requests", session?.me.id],
    queryFn: () => listSellerCancelRequests(session!),
    enabled: session !== null,
  });
}

/** Supported carriers for waybill entry. The list changes only with a deploy, so it is fetched once per session. */
export function useSellerCarriers() {
  const { session } = useAuth();
  return useQuery({
    queryKey: ["seller", "carriers", session?.me.id],
    queryFn: () => listSellerCarriers(session!),
    enabled: session !== null,
    staleTime: Infinity,
  });
}

/** Refreshes every order-derived view (lists, cancel requests, to-do counts, sidebar badges) after a write. */
export function useRefreshSellerData() {
  const queryClient = useQueryClient();
  return () =>
    Promise.all(
      [["seller", "orders"], ["seller", "cancel-requests"], ["seller", "dashboard"]].map((queryKey) =>
        queryClient.invalidateQueries({ queryKey }),
      ),
    );
}
