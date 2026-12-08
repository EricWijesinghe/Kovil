import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { AdminUser, Me } from "../api/types";
import { mayEditUserRole, ROLES, type Role } from "../auth/policy";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, Panel, PageTitle, EmptyState } from "../ui/primitives";
import { t } from "../i18n/useT";

const DEBOUNCE_MS = 300;

export function UsersScreen() {
  return <Gate min="ADMIN">{(me) => <Users me={me} />}</Gate>;
}

function Users({ me }: { me: Me }) {
  const [text, setText] = useState("");
  const [search, setSearch] = useState("");
  useEffect(() => {
    const h = setTimeout(() => setSearch(text.trim()), DEBOUNCE_MS);
    return () => clearTimeout(h);
  }, [text]);
  const q = useQuery({ queryKey: ["users", search], queryFn: () => api.users(search) });
  return (
    <>
      <PageTitle>{t("o.users")}</PageTitle>
      <div className="mb-4">
        <Field label={t("cn.userSearch")} value={text} onChange={(e) => setText(e.target.value)} autoCapitalize="none" />
      </div>
      {q.isPending ? <Loading label={t("c.loading")} /> : q.isError ? (
        <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />
      ) : q.data.items.length === 0 ? <EmptyState label={t("c.noResults")} /> : (
        <div className="flex flex-col gap-3">
          {q.data.items.map((u) => <UserRow key={u.id} u={u} me={me} />)}
        </div>
      )}
    </>
  );
}

function UserRow({ u, me }: { u: AdminUser; me: Me }) {
  const qc = useQueryClient();
  const [error, setError] = useState<string>();
  const run = (fn: () => Promise<void>) =>
    fn().then(
      () => { setError(undefined); void qc.invalidateQueries({ queryKey: ["users"] }); },
      (e: unknown) => setError(errorMessage(e)),
    );
  const grantable = ROLES.filter((r): r is Role => r !== u.role && mayEditUserRole(me.role, me.id, u, r));
  const canSuspend = mayEditUserRole(me.role, me.id, u, u.role);
  return (
    <Panel className="flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="font-medium">{u.displayName}</span>
        <span className="flex items-center gap-2">
          <Badge label={t(`roles.${u.role}`)} tone="teal" />
          <Badge label={t(u.status === "ACTIVE" ? "cn.statusActive" : "cn.statusSuspended")} tone={u.status === "ACTIVE" ? "success" : "danger"} />
        </span>
      </div>
      <Muted>#{u.id} · {u.phoneMasked ?? "—"}</Muted>
      {grantable.length > 0 || canSuspend ? (
        <div className="flex flex-wrap gap-2">
          {grantable.map((r) => (
            <Button key={r} variant="ghost" onClick={() => void run(() => api.setRole(u.id, r))}>
              {t("cn.roleAssign")}: {t(`roles.${r}`)}
            </Button>
          ))}
          {canSuspend ? (
            <Button variant="ghost" onClick={() => void run(() => api.setStatus(u.id, u.status === "ACTIVE" ? "LOCKED" : "ACTIVE"))}>
              {t(u.status === "ACTIVE" ? "o.suspend" : "o.activate")}
            </Button>
          ) : null}
        </div>
      ) : null}
      {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
    </Panel>
  );
}
