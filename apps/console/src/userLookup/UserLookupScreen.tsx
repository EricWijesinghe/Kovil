import { useQuery } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createUserLookupApi } from "../api/userLookup";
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
    // The server refuses fewer than two characters; do not ask for them.
    queryFn: () => (q !== null && q.trim().length >= 2 ? lookupApi.search(q) : Promise.resolve({ items: [], nextCursor: null })),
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
      {search.data?.items.length === 0 ? <Muted>{t("lookup.empty")}</Muted> : null}
      {(search.data?.items.length ?? 0) > 0 ? (
        <Panel className="overflow-x-auto p-0">
          <table className="w-full text-left text-sm">
            <thead>
              <tr>
                <th scope="col">{t("lookup.col.id")}</th>
                <th scope="col">{t("lookup.col.name")}</th>
                <th scope="col">{t("lookup.email")}</th>
                <th scope="col">{t("lookup.phone")}</th>
                <th scope="col">{t("lookup.col.nationality")}</th>
                <th scope="col">{t("lookup.col.joined")}</th>
                <th scope="col">{t("lookup.orders")}</th>
                <th scope="col" />
              </tr>
            </thead>
            <tbody>
              {search.data?.items.map((u) => (
                <tr key={u.id} aria-selected={selected === u.id}>
                  <td className="tabular-nums">{u.id.slice(0, 8)}</td>
                  <td>{u.displayName}</td>
                  <td className="tabular-nums">{u.emailMasked ?? "—"}</td>
                  <td className="tabular-nums">{u.phoneMasked ?? t("lookup.noPhone")}</td>
                  <td className="tabular-nums">{u.nationalityCode ?? "—"}</td>
                  <td className="tabular-nums">{u.joinedAt?.slice(0, 10) ?? "—"}</td>
                  <td className="tabular-nums">{u.orderCount}</td>
                  <td>
                    <Button variant="ghost" aria-pressed={selected === u.id} onClick={() => setSelected(u.id)}>{t("lookup.viewPersonal")}</Button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </Panel>
      ) : null}
      {selected ? <UserDetail key={selected} id={selected} /> : null}
    </>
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
      <RevealPanel userId={id} memberNo={u.id.slice(0, 8)} />
      <RevealLog userId={id} />
      <WithdrawControl userId={id} />
      <SupportSections orders={u.orders} tickets={u.tickets} sanctions={u.sanctions} consents={u.consents} />
    </Panel>
  );
}
