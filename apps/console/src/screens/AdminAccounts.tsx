import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { AdminUser, AuditEntry, Me } from "../api/types";
import {
  accountRoleLabelKey,
  auditActionKey,
  canAddAdmins,
  grantableRoleOptions,
  isAdminAccount,
  optionKey,
  type RoleOption,
  type StaffPreset,
} from "../auth/adminAccounts";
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

type PendingChange = { user: AdminUser; role: Role; preset: StaffPreset | null; label: string };

const optionLabel = (o: RoleOption): string => t(`adminAccounts.roleOption.${o.preset ?? o.role}`);
const optionFromKey = (options: RoleOption[], key: string): RoleOption | undefined =>
  options.find((o) => optionKey(o) === key);

function AdminAccounts({ me }: { me: Me }) {
  const qc = useQueryClient();
  const [text, setText] = useState("");
  const [search, setSearch] = useState("");
  const [pending, setPending] = useState<PendingChange>();
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState<string>();
  useEffect(() => {
    const h = setTimeout(() => setSearch(text.trim()), DEBOUNCE_MS);
    return () => clearTimeout(h);
  }, [text]);
  const q = useQuery({ queryKey: ["users", search], queryFn: () => api.users(search) });
  const history = useQuery({ queryKey: ["audit", "admin-accounts"], queryFn: () => api.audit({}) });

  const confirm = (reason: string) => {
    if (!pending) return;
    const { user, role, preset } = pending;
    setPending(undefined);
    setAdding(false);
    api.setRole(user.id, role, reason, preset ?? undefined).then(
      () => { setError(undefined); void qc.invalidateQueries({ queryKey: ["users"] }); },
      (e: unknown) => setError(errorMessage(e)),
    );
  };

  const admins = q.data?.items.filter(isAdminAccount) ?? [];
  return (
    <>
      <PageTitle aside={canAddAdmins(me.role) ? <Button onClick={() => setAdding((v) => !v)}>{t("adminAccounts.addAdmin")}</Button> : undefined}>
        {t("adminAccounts.title")}
      </PageTitle>
      <Muted>{t("adminAccounts.hint")}</Muted>
      {adding && canAddAdmins(me.role) ? (
        <AddAdminPanel me={me} onPick={(user, o) => setPending({ user, role: o.role, preset: o.preset, label: optionLabel(o) })} />
      ) : null}
      <div className="my-4">
        <Field label={t("cn.userSearch")} value={text} onChange={(e) => setText(e.target.value)} autoCapitalize="none" />
      </div>
      {error ? <p role="alert" className="mb-3 text-sm text-danger">{error}</p> : null}
      {q.isPending ? <Loading label={t("c.loading")} /> : q.isError ? (
        <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />
      ) : admins.length === 0 ? <Muted>{t("adminAccounts.empty")}</Muted> : (
        <AccountTable admins={admins} me={me} onChangeRole={(user, o) => setPending({ user, role: o.role, preset: o.preset, label: optionLabel(o) })} />
      )}
      <AuditHistory entries={history.data?.items ?? []} names={admins} loading={history.isPending} />
      {pending ? (
        <ReasonModal
          title={t("adminAccounts.reasonTitle", { role: pending.label })}
          body={t("adminAccounts.reasonBody", { name: pending.user.displayName, role: pending.label })}
          confirmLabel={t("adminAccounts.confirm")}
          onConfirm={confirm}
          onCancel={() => setPending(undefined)}
        />
      ) : null}
    </>
  );
}

/** Developer-only: find a member, pick the console role, then the reason modal confirms (server re-checks). */
type OnPick = (u: AdminUser, o: RoleOption) => void;
const optionsFor = (me: Me, u: AdminUser): RoleOption[] => grantableRoleOptions(me, u);

function AddAdminPanel({ me, onPick }: { me: Me; onPick: OnPick }) {
  const [text, setText] = useState("");
  const [search, setSearch] = useState("");
  const [chosen, setChosen] = useState<AdminUser>();
  const [choice, setChoice] = useState("");
  useEffect(() => {
    const h = setTimeout(() => setSearch(text.trim()), DEBOUNCE_MS);
    return () => clearTimeout(h);
  }, [text]);
  const q = useQuery({ queryKey: ["users", "add", search], queryFn: () => api.users(search), enabled: search.length > 0 });
  const candidates = q.data?.items.filter((u) => !isAdminAccount(u) && u.status !== "SUSPENDED") ?? [];
  const options = chosen ? optionsFor(me, chosen) : [];
  const picked = optionFromKey(options, choice);

  return (
    <Panel className="mt-4">
      <h2 className="mb-1 text-base font-semibold">{t("adminAccounts.addTitle")}</h2>
      <Muted>{t("adminAccounts.addHint")}</Muted>
      <div className="mt-3 grid gap-3">
        <Field label={t("adminAccounts.addSearch")} value={text} onChange={(e) => { setText(e.target.value); setChosen(undefined); }} autoCapitalize="none" />
        {search.length > 0 && !chosen ? (
          candidates.length === 0 ? <Muted>{t("adminAccounts.addNone")}</Muted> : (
            <ul className="divide-y divide-black/10">
              {candidates.map((u) => (
                <li key={u.id} className="flex items-center justify-between gap-3 py-2 text-sm">
                  <span>{u.displayName} · {u.phoneMasked ?? "—"}</span>
                  <Button variant="ghost" onClick={() => setChosen(u)}>{t("adminAccounts.addPick")}</Button>
                </li>
              ))}
            </ul>
          )
        ) : null}
        {chosen ? (
          <div className="flex flex-wrap items-center gap-2">
            <span className="text-sm">{t("adminAccounts.addSelected", { name: chosen.displayName })}</span>
            <select aria-label={t("adminAccounts.pickRole")} value={choice} onChange={(e) => setChoice(e.target.value)}
              className="min-h-10 rounded-[10px] border border-[#cccccc] bg-white px-3 text-sm">
              <option value="">{t("adminAccounts.pickRole")}</option>
              {options.map((o) => <option key={optionKey(o)} value={optionKey(o)}>{optionLabel(o)}</option>)}
            </select>
            <Button disabled={!picked} onClick={() => picked && onPick(chosen, picked)}>{t("adminAccounts.addApply")}</Button>
          </div>
        ) : null}
      </div>
    </Panel>
  );
}

function RoleControl({ me, user, onChangeRole }: { me: Me; user: AdminUser; onChangeRole: OnPick }) {
  const options = optionsFor(me, user);
  const [choice, setChoice] = useState("");
  const picked = optionFromKey(options, choice);
  if (options.length === 0) return null;
  return (
    <div className="flex flex-wrap items-center gap-2">
      <select aria-label={t("adminAccounts.pickRole")} value={choice} onChange={(e) => setChoice(e.target.value)}
        className="min-h-10 rounded-[10px] border border-[#cccccc] bg-white px-3 text-sm">
        <option value="">{t("adminAccounts.pickRole")}</option>
        {options.map((o) => <option key={optionKey(o)} value={optionKey(o)}>{optionLabel(o)}</option>)}
      </select>
      <Button variant="ghost" disabled={!picked} onClick={() => picked && onChangeRole(user, picked)}>{t("adminAccounts.applyRole")}</Button>
    </div>
  );
}

function AccountTable({ admins, me, onChangeRole }: { admins: AdminUser[]; me: Me; onChangeRole: OnPick }) {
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
                  <Badge label={t(accountRoleLabelKey(u))} />
                  <RoleControl me={me} user={u} onChangeRole={onChangeRole} />
                </div>
              </td>
              <td>
                <Badge label={t(u.twoFactorEnabled ? "adminAccounts.twoFactorOn" : "adminAccounts.twoFactorOff")} tone={u.twoFactorEnabled ? "success" : "saffron"} />
              </td>
              <td>
                {u.lastAction && u.lastActionAt ? `${t(auditActionKey(u.lastAction))} · ${u.lastActionAt.slice(5, 16).replace("T", " ")}` : "—"}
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
                  <td>{t(auditActionKey(e.action))}</td>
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
