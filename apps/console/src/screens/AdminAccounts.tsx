import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { AdminUser, AuditEntry, Me } from "../api/types";
import { grantableConsoleRoles, isAdminAccount } from "../auth/adminAccounts";
import type { Role } from "../auth/policy";
import { Gate } from "../ui/Gate";
import { ReasonModal } from "../ui/ReasonModal";
import { Badge, Button, Failed, Field, Loading, Muted, Panel, PageTitle } from "../ui/primitives";
import { t } from "../i18n/useT";

const DEBOUNCE_MS = 300;
const HISTORY_ROWS = 20;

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
  const history = useQuery({ queryKey: ["audit", "admin-accounts"], queryFn: () => api.audit({}) });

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
        <AccountTable admins={admins} me={me} onChangeRole={(user, role) => setPending({ user, role })} />
      )}
      <AuditHistory entries={history.data?.items ?? []} names={admins} loading={history.isPending} />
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

function AccountTable({ admins, me, onChangeRole }: { admins: AdminUser[]; me: Me; onChangeRole: (u: AdminUser, r: Role) => void }) {
  return (
    <Panel className="overflow-x-auto p-0">
      <table className="w-full text-left text-sm">
        <thead>
          <tr>
            <th>{t("adminAccounts.col.name")}</th>
            <th>{t("adminAccounts.col.email")}</th>
            <th>{t("adminAccounts.col.role")}</th>
            <th>{t("adminAccounts.col.twoFactor")}</th>
            <th>{t("adminAccounts.col.lastAction")}</th>
          </tr>
        </thead>
        <tbody>
          {admins.map((u) => (
            <tr key={u.id}>
              <td>{u.displayName}</td>
              <td>{u.emailMasked ?? "—"}</td>
              <td>
                <div className="flex flex-wrap items-center gap-2">
                  <Badge label={t(`roles.${u.role}`)} />
                  {grantableConsoleRoles(me, u).map((r) => (
                    <Button key={r} variant="ghost" onClick={() => onChangeRole(u, r)}>
                      {t("adminAccounts.changeRole", { role: t(`roles.${r}`) })}
                    </Button>
                  ))}
                </div>
              </td>
              <td>
                <Badge label={t(u.twoFactorEnabled ? "adminAccounts.twoFactorOn" : "adminAccounts.twoFactorOff")} tone={u.twoFactorEnabled ? "success" : "saffron"} />
              </td>
              <td>
                {u.lastAction && u.lastActionAt ? `${u.lastAction} · ${u.lastActionAt.slice(5, 16).replace("T", " ")}` : "—"}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </Panel>
  );
}

function AuditHistory({ entries, names, loading }: { entries: AuditEntry[]; names: AdminUser[]; loading: boolean }) {
  const nameOf = (actorId: string | null) => names.find((u) => u.id === actorId)?.displayName ?? actorId ?? "system";
  return (
    <section className="mt-6">
      <h2 className="mb-3 text-base font-semibold">{t("adminAccounts.history.title")}</h2>
      {loading ? <Loading label={t("c.loading")} /> : entries.length === 0 ? <Muted>{t("adminAccounts.history.empty")}</Muted> : (
        <Panel className="overflow-x-auto p-0">
          <table className="w-full text-left text-sm">
            <thead>
              <tr>
                <th>{t("adminAccounts.history.col.at")}</th>
                <th>{t("adminAccounts.history.col.admin")}</th>
                <th>{t("adminAccounts.history.col.action")}</th>
                <th>{t("adminAccounts.history.col.target")}</th>
              </tr>
            </thead>
            <tbody>
              {entries.slice(0, HISTORY_ROWS).map((e) => (
                <tr key={e.id}>
                  <td>{e.occurredAt.slice(5, 16).replace("T", " ")}</td>
                  <td>{nameOf(e.actorId)}</td>
                  <td>{e.action}</td>
                  <td>{e.targetId ? `${e.targetType}:${e.targetId}` : e.targetType}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </Panel>
      )}
    </section>
  );
}
