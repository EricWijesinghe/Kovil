import type { ReactNode } from "react";
import { atLeast, type Role } from "../auth/policy";
import type { Me } from "../api/types";
import { useSession } from "../auth/useSession";
import { t } from "../i18n/useT";
import { Loading, Panel } from "./primitives";

/** UX gate only; the server enforces every role on every call. */
export function Gate({ min, children }: { min: Role; children: (me: Me) => ReactNode }) {
  const me = useSession();
  if (me === undefined) return <Loading label={t("c.loading")} />;
  if (me === null) return null;
  if (!atLeast(me.role, min)) return <Panel><p className="text-white/90">{t("cn.noAccess")}</p></Panel>;
  return <>{children(me)}</>;
}
