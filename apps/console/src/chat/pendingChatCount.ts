import { useQuery } from "@tanstack/react-query";
import { createApiClient } from "../api/client";
import { env } from "../api/instance";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { createClaimApi } from "../claims/claimApi";
import { createChatEscalationApi } from "./chatEscalationApi";

const ESCALATION_PERMISSION = "chat:escalation:read";
const REFRESH_MS = 60_000;
const client = createApiClient(env, navigator.language);
const chatEscalationApi = createChatEscalationApi(client);
const claimApi = createClaimApi(client);

/** Overdue chats plus help requests; undefined until both lists load, so the badge never shows a guess. */
export const pendingChatCount = (overdue: readonly unknown[] | undefined, help: readonly unknown[] | undefined): number | undefined =>
  overdue === undefined || help === undefined ? undefined : overdue.length + help.length;

/**
 * Count behind the 채팅·클레임 badge: the same two queries (and cache keys) the escalation screen uses.
 * Fetches only with chat:escalation:read; the server re-checks every call.
 */
export function usePendingChatCount(): number | undefined {
  const perms = usePermissions(true);
  const enabled = hasPermission(perms.data, ESCALATION_PERMISSION);
  const overdue = useQuery({
    queryKey: ["chat", "escalations"],
    queryFn: () => chatEscalationApi.list(),
    refetchInterval: REFRESH_MS,
    enabled,
  });
  const help = useQuery({
    queryKey: ["claims", "help"],
    queryFn: () => claimApi.helpClaims(),
    refetchInterval: REFRESH_MS,
    enabled,
  });
  return enabled ? pendingChatCount(overdue.data, help.data) : undefined;
}
