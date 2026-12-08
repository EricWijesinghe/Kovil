import { useQuery } from "@tanstack/react-query";
import { api } from "../api/instance";
import { ApiError } from "../api/client";
import type { Me } from "../api/types";
import { isConsoleRole } from "./policy";

/** Shared by the hook and route guards. `null` means signed out. */
export const sessionQueryOptions = {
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
} as const;

/** Raw session query: `data` is the staff user, `null` when signed out, `undefined` while loading. */
export function useSessionQuery() {
  return useQuery(sessionQueryOptions);
}

/** `undefined` while loading, `null` when signed out or not a console role, otherwise the staff user. */
export function useSession(): Me | null | undefined {
  const data = useSessionQuery().data;
  if (data && !isConsoleRole(data.role)) return null;
  return data;
}
