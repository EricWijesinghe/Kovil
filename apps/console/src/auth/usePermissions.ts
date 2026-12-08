import { useQuery } from "@tanstack/react-query";
import { createPermissionsApi } from "../api/permissions";
import { client } from "../api/instance";

const permissionsApi = createPermissionsApi(client);

/** Caller's permission codes; 30 s stale time matches the server-side cache. */
export const usePermissions = (enabled: boolean) =>
  useQuery({ queryKey: ["me-permissions"], queryFn: () => permissionsApi.mine(), enabled, staleTime: 30_000 });
