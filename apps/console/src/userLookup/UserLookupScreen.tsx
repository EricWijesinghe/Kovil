import { useQuery } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createAdminApi } from "../api/admin";
import { createUserLookupApi, type MaskedMember, type RevealedContact } from "../api/userLookup";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, PageTitle } from "../ui/primitives";
import { canRevealPii } from "../trust/trustRules";
import { useSession } from "../auth/useSession";
import { RevealDialog } from "./RevealDialog";
import { RevealLog } from "./RevealLog";
import { memberNumber } from "./revealRules";

const client = createApiClient(env, navigator.language);
const lookupApi = createUserLookupApi(client);
const adminApi = createAdminApi(client);
const MIN_QUERY_LENGTH = 2;

export function UserLookupScreen() {
  return <Gate min="STAFF">{() => <UserLookupView />}</Gate>;
}

function UserLookupView() {
  const me = useSession();
  const [input, setInput] = useState("");
  const [q, setQ] = useState<string | null>(null);
  const [revealing, setRevealing] = useState<MaskedMember | null>(null);
  const [revealed, setRevealed] = useState<Record<string, RevealedContact>>({});
  const search = useQuery({ queryKey: ["user-search", q], queryFn: () => lookupApi.search(q ?? ""), enabled: q !== null });
  const canAct = me !== undefined && me !== null && canRevealPii(me.role);

  const submit = (e: FormEvent) => {
    e.preventDefault();
    const next = input.trim();
    setQ(next.length >= MIN_QUERY_LENGTH ? next : null);
  };

  return (
    <>
      <PageTitle>{t("lookup.title")}</PageTitle>
      <form onSubmit={submit} className="mb-4 flex gap-2">
        <Field label={t("lookup.query")} hint={t("lookup.hint")} value={input} onChange={(e) => setInput(e.target.value)} />
        <Button type="submit" className="self-end">{t("lookup.search")}</Button>
      </form>
      {q !== null && search.isPending ? <Loading label={t("c.loading")} /> : null}
      {search.isError ? <Failed message={errorMessage(search.error)} retryLabel={t("c.retry")} onRetry={() => void search.refetch()} /> : null}
      {search.data?.length === 0 ? <Muted>{t("lookup.empty")}</Muted> : null}
      {search.data && search.data.length > 0 ? (
        <MemberTable
          members={search.data}
          revealed={revealed}
          canAct={canAct}
          onReveal={setRevealing}
          onWithdraw={(m) => void withdraw(m, search.refetch)}
        />
      ) : null}
      {revealing ? (
        <RevealDialog
          member={revealing}
          onRevealed={(contact) => {
            setRevealed((prev) => ({ ...prev, [revealing.id]: contact }));
            setRevealing(null);
          }}
          onClose={() => setRevealing(null)}
        />
      ) : null}
      {canAct ? <RevealLog /> : null}
    </>
  );
}

async function withdraw(member: MaskedMember, refetch: () => Promise<unknown>) {
  if (!window.confirm(t("lookup.withdrawBody"))) return;
  await adminApi.setStatus(member.id, "DELETED");
  await refetch();
}

function MemberTable(props: {
  members: MaskedMember[];
  revealed: Record<string, RevealedContact>;
  canAct: boolean;
  onReveal: (m: MaskedMember) => void;
  onWithdraw: (m: MaskedMember) => void;
}) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead className="text-start text-dim">
          <tr>
            <th className="text-start font-medium">{t("lookup.colMember")}</th>
            <th className="text-start font-medium">{t("lookup.colName")}</th>
            <th className="text-start font-medium">{t("lookup.colEmail")}</th>
            <th className="text-start font-medium">{t("lookup.colPhone")}</th>
            <th className="text-start font-medium">{t("lookup.colStatus")}</th>
            <th className="text-start font-medium">{t("lookup.colJoined")}</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {props.members.map((m) => {
            const contact = props.revealed[m.id];
            return (
              <tr key={m.id} className="border-t border-black/5 align-top">
                <td className="tabular-nums">{memberNumber(m.id)}</td>
                <td>{m.name ?? "—"}</td>
                <td className="tabular-nums">{contact ? contact.email ?? "—" : m.emailMasked ?? "—"}</td>
                <td className="tabular-nums">{contact ? contact.phone ?? "—" : m.phoneMasked ?? t("lookup.noPhone")}</td>
                <td>{m.status}</td>
                <td className="tabular-nums">{new Date(m.joinedAt).toLocaleDateString()}</td>
                <td className="flex gap-2 justify-end">
                  {props.canAct && !contact ? <Button variant="ghost" onClick={() => props.onReveal(m)}>{t("lookup.showContacts")}</Button> : null}
                  {props.canAct && m.status !== "DELETED" ? <Button variant="danger" onClick={() => props.onWithdraw(m)}>{t("lookup.withdraw")}</Button> : null}
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
