import { useQuery } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createUserLookupApi, type UserSearchHit } from "../api/userLookup";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { RevealLog } from "./RevealLog";
import { RevealPanel } from "./RevealPanel";
import { SupportSections } from "./SupportSections";
import { WithdrawControl } from "./WithdrawControl";

const lookupApi = createUserLookupApi(createApiClient(env, navigator.language));
const MIN_QUERY_LENGTH = 2;

export function UserLookupScreen() {
  return <Gate min="STAFF">{() => <UserLookupView />}</Gate>;
}

function UserLookupView() {
  const [input, setInput] = useState("");
  const [q, setQ] = useState<string | null>(null);
  const [selected, setSelected] = useState<string | null>(null);
  const search = useQuery({
    queryKey: ["user-search", q],
    queryFn: () => lookupApi.search(q ?? ""),
    enabled: q !== null,
  });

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
      {search.data && search.data.length > 0 ? <MemberTable hits={search.data} selected={selected} onSelect={setSelected} /> : null}
      {selected ? <UserDetail key={selected} id={selected} /> : null}
    </>
  );
}

/** Masked member rows. Only the reveal button in a row can open the unmasked view, through the reveal flow. */
function MemberTable({ hits, selected, onSelect }: { hits: UserSearchHit[]; selected: string | null; onSelect: (id: string) => void }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-start text-sm tabular-nums">
        <thead className="text-dim">
          <tr>
            <th className="p-2 text-start font-medium">{t("lookup.memberNo")}</th>
            <th className="p-2 text-start font-medium">{t("lookup.name")}</th>
            <th className="p-2 text-start font-medium">{t("lookup.email")}</th>
            <th className="p-2 text-start font-medium">{t("lookup.phone")}</th>
            <th className="p-2 text-start font-medium">{t("lookup.joined")}</th>
            <th className="p-2 text-end font-medium">{t("lookup.orders")}</th>
            <th className="p-2"><span className="sr-only">{t("lookup.actions")}</span></th>
          </tr>
        </thead>
        <tbody>
          {hits.map((u) => (
            <tr key={u.id} className="border-t border-hairline">
              <td className="p-2">{u.id.slice(0, 8)}</td>
              <td className="p-2">{u.displayName}</td>
              <td className="p-2">{u.emailMasked ?? t("lookup.noEmail")}</td>
              <td className="p-2">{u.phoneMasked ?? t("lookup.noPhone")}</td>
              <td className="p-2">{u.joinedAt.slice(0, 10)}</td>
              <td className="p-2 text-end">{u.orderCount}</td>
              <td className="p-2 text-end">
                <Button variant="ghost" aria-pressed={selected === u.id} onClick={() => onSelect(u.id)}>
                  {t("lookup.viewDetail")}
                </Button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function UserDetail({ id }: { id: string }) {
  const view = useQuery({ queryKey: ["support-view", id], queryFn: () => lookupApi.supportView(id) });
  if (view.isPending) return <Loading label={t("c.loading")} />;
  if (view.isError) return <Failed message={errorMessage(view.error)} retryLabel={t("c.retry")} onRetry={() => void view.refetch()} />;
  const u = view.data;
  return (
    <Panel className="mt-6 flex flex-col gap-4">
      <h2 className="font-semibold">{u.displayName} · <span className="tabular-nums">{u.id.slice(0, 8)}</span></h2>
      <dl className="grid grid-cols-[auto_1fr] gap-x-4 gap-y-1 text-sm">
        <dt className="text-dim">{t("lookup.phone")}</dt>
        <dd className="tabular-nums">{u.phoneMasked ?? "—"}</dd>
        <dt className="text-dim">{t("lookup.email")}</dt>
        <dd className="tabular-nums">{u.emailMasked ?? "—"}</dd>
        <dt className="text-dim">{t("lookup.status")}</dt>
        <dd>{u.status} · {u.roles.join(", ")}</dd>
      </dl>
      <RevealPanel userId={id} />
      <RevealLog userId={id} />
      <WithdrawControl userId={id} />
      <SupportSections orders={u.orders} tickets={u.tickets} sanctions={u.sanctions} consents={u.consents} />
    </Panel>
  );
}
