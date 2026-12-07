import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import { ApiError } from "../api/client";
import type { Me } from "../api/types";

/** `undefined` while loading, `null` when signed out, otherwise the staff user. */
export function useSession(): Me | null | undefined {
  const q = useQuery({
    queryKey: ["me"],
    queryFn: async (): Promise<Me | null> => {
      try {
        return await api.me();
      } catch (e) {
        if (e instanceof ApiError && e.status === 401) return null;
        throw e;
      }
    },
    retry: false,
    staleTime: 30_000,
  });
  return q.data;
}
