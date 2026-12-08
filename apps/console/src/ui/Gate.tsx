import type { ReactNode } from "react";
import { atLeast, type Role } from "../auth/policy";
import type { Me } from "../api/types";
import { hasPermission } from "../api/permissions";
import { usePermissions } from "../auth/usePermissions";
import { useSession } from "../auth/useSession";
import { t } from "../i18n/useT";
import { Loading, Panel } from "./primitives";

const NoAccess = () => <Panel><p className="text-ink">{t("cn.noAccess")}</p></Panel>;

/**
 * UX gate only; the server enforces every role and permission on every call.
 * `perm` additionally requires that code in /v1/me/permissions (fails closed while unknown).
 */
export function Gate({ min, perm, children }: { min: Role; perm?: string; children: (me: Me) => ReactNode }) {
  const me = useSession();
  const perms = usePermissions(perm !== undefined);
  if (me === undefined) return <Loading label={t("c.loading")} />;
  if (me === null) return null;
  if (!atLeast(me.role, min)) return <NoAccess />;
  if (perm === undefined) return <>{children(me)}</>;
  if (perms.isPending) return <Loading label={t("c.loading")} />;
  if (!hasPermission(perms.data, perm)) return <NoAccess />;
  return <>{children(me)}</>;
}
