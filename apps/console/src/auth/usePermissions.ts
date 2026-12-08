import { useQuery, type QueryClient } from "@tanstack/react-query";
import { createPermissionsApi } from "../api/permissions";
import { client } from "../api/instance";

const permissionsApi = createPermissionsApi(client);

/** Caller's permission codes; 30 s stale time matches the server-side cache. Shared by Gate and route guards. */
export const permissionsQueryOptions = {
  queryKey: ["me-permissions"],
  queryFn: () => permissionsApi.mine(),
  staleTime: 30_000,
} as const;

export const usePermissions = (enabled: boolean) => useQuery({ ...permissionsQueryOptions, enabled });

/** Reuses the cached codes; resolves `undefined` on failure so callers fail closed. */
export const loadPermissions = (qc: QueryClient) => qc.ensureQueryData(permissionsQueryOptions).catch(() => undefined);
