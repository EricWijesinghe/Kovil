import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { AdminUser, Me } from "../api/types";
import { CONSOLE_ROLES, isConsoleRole, mayEditUserRole, type Role } from "../auth/policy";
import { Gate } from "../ui/Gate";
import { ReasonModal } from "../ui/ReasonModal";
import { Badge, Button, Failed, Field, Loading, Muted, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";

const DEBOUNCE_MS = 300;

/** Admin accounts are the users holding a console role (STAFF, ADMIN, DEVELOPER). */
export const isAdminAccount = (u: AdminUser): boolean => isConsoleRole(u.role);

/** Console roles `me` may move `u` to. The server re-checks every grant. */
export const grantableConsoleRoles = (me: Me, u: AdminUser): Role[] =>
  CONSOLE_ROLES.filter((r) => r !== u.role && mayEditUserRole(me.role, me.id, u, r));

export function AdminAccountsScreen() {
  return <Gate min="ADMIN">{(me) => <AdminAccounts me={me} />}</Gate>;
}

type PendingChange = { user: AdminUser; role: Role };

function AdminAccounts({ me }: { me: Me }) {
  const qc = useQueryClient();
  const [text, setText] = useState("");
  const [search, setSearch] = useState("");
  const [pending, setPending] = useState<PendingChange>();
  const [error, setError] = useState<string>();
  useEffect(() => {
    const h = setTimeout(() => setSearch(text.trim()), DEBOUNCE_MS);
    return () => clearTimeout(h);
  }, [text]);
  const q = useQuery({ queryKey: ["users", search], queryFn: () => api.users(search) });

  const confirm = (reason: string) => {
    if (!pending) return;
    const { user, role } = pending;
    setPending(undefined);
    api.setRole(user.id, role, reason).then(
      () => { setError(undefined); void qc.invalidateQueries({ queryKey: ["users"] }); },
      (e: unknown) => setError(errorMessage(e)),
    );
  };

  const admins = q.data?.items.filter(isAdminAccount) ?? [];
  return (
    <>
      <PageTitle>{t("adminAccounts.title")}</PageTitle>
      <Muted>{t("adminAccounts.hint")}</Muted>
      <div className="my-4">
        <Field label={t("cn.userSearch")} value={text} onChange={(e) => setText(e.target.value)} autoCapitalize="none" />
      </div>
      {error ? <p role="alert" className="mb-3 text-sm text-danger">{error}</p> : null}
      {q.isPending ? <Loading label={t("c.loading")} /> : q.isError ? (
        <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />
      ) : admins.length === 0 ? <Muted>{t("adminAccounts.empty")}</Muted> : (
        <div className="flex flex-col gap-3">
          {admins.map((u) => (
            <Panel key={u.id} className="flex flex-col gap-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="font-medium">{u.displayName}</span>
                <span className="flex items-center gap-2">
                  <Badge label={t(`roles.${u.role}`)} />
                  <Badge label={t(u.status === "ACTIVE" ? "cn.statusActive" : "cn.statusSuspended")} tone={u.status === "ACTIVE" ? "success" : "danger"} />
                </span>
              </div>
              <Muted>#{u.id} · {u.phoneMasked ?? "—"}</Muted>
              <div className="flex flex-wrap gap-2">
                {grantableConsoleRoles(me, u).map((r) => (
                  <Button key={r} variant="ghost" onClick={() => setPending({ user: u, role: r })}>
                    {t("adminAccounts.changeRole", { role: t(`roles.${r}`) })}
                  </Button>
                ))}
              </div>
            </Panel>
          ))}
        </div>
      )}
      {pending ? (
        <ReasonModal
          title={t("adminAccounts.reasonTitle", { role: t(`roles.${pending.role}`) })}
          body={t("adminAccounts.reasonBody", { name: pending.user.displayName, role: t(`roles.${pending.role}`) })}
          confirmLabel={t("adminAccounts.confirm")}
          onConfirm={confirm}
          onCancel={() => setPending(undefined)}
        />
      ) : null}
    </>
  );
}
