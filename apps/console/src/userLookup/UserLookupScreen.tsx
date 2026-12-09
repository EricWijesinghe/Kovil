import { useQuery } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createUserLookupApi } from "../api/userLookup";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { RevealPanel } from "./RevealPanel";
import { SupportSections } from "./SupportSections";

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
      <ul className="flex flex-col gap-2">
        {(search.data?.items ?? []).map((u) => (
          <li key={u.id}>
            <Button variant="ghost" className="flex w-full justify-between" aria-pressed={selected === u.id} onClick={() => setSelected(u.id)}>
              <span>{u.displayName}</span>
              <Badge label={u.phoneMasked ?? t("lookup.noPhone")} />
            </Button>
          </li>
        ))}
      </ul>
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
      <RevealPanel userId={id} />
      <SupportSections orders={u.orders} tickets={u.tickets} sanctions={u.sanctions} consents={u.consents} />
    </Panel>
  );
}
