import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { type ChangeEvent, useState } from "react";
import { createDealsAdminApi, type DealView } from "../api/deals";
import { createApiClient } from "../api/client";
import { env } from "../api/instance";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { type DealForm, type DealItemForm, toDealRequest, toItemRequest, validateDealForm, validateItemForm } from "./dealRules";

const dealsApi = createDealsAdminApi(createApiClient(env, navigator.language));
const QUERY_KEY = ["deals", "admin"];
const EMPTY_DEAL: DealForm = { title: "", startsAt: "", endsAt: "" };
const EMPTY_ITEM: DealItemForm = { skuPublicId: "", dealPrice: "", stockCap: "", perUserLimit: "1" };

/** Time-deal manager: schedule slots, add SKUs at deal prices with caps, and cancel. */
export function DealManagerScreen() {
  return <Gate min="ADMIN">{() => <DealManager />}</Gate>;
}

function DealManager() {
  const list = useQuery({ queryKey: QUERY_KEY, queryFn: () => dealsApi.list() });
  return (
    <>
      <PageTitle>{t("dealAdmin.title")}</PageTitle>
      <div className="flex flex-col gap-4">
        <DealCreateForm />
        {list.isPending ? <Loading label={t("cn.loading")} /> : null}
        {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("cn.retry")} onRetry={() => void list.refetch()} /> : null}
        {list.data?.map((d) => <DealCard key={d.id} deal={d} />)}
      </div>
    </>
  );
}

function DealCreateForm() {
  const qc = useQueryClient();
  const [form, setForm] = useState<DealForm>(EMPTY_DEAL);
  const [errors, setErrors] = useState<string[]>([]);
  const create = useMutation({
    mutationFn: (f: DealForm) => dealsApi.create(toDealRequest(f)),
    onSuccess: () => {
      setForm(EMPTY_DEAL);
      void qc.invalidateQueries({ queryKey: QUERY_KEY });
    },
  });
  const set = (k: keyof DealForm) => (e: ChangeEvent<HTMLInputElement>) => setForm({ ...form, [k]: e.target.value });
  const submit = () => {
    const problems = validateDealForm(form, new Date());
    setErrors(problems);
    if (problems.length === 0) create.mutate(form);
  };
  return (
    <Panel>
      <p className="font-medium text-white">{t("dealAdmin.newDeal")}</p>
      <div className="mt-3 grid grid-cols-3 gap-3">
        <Field label={t("dealAdmin.dealTitle")} value={form.title} onChange={set("title")} />
        <Field label={t("dealAdmin.startsAt")} type="datetime-local" value={form.startsAt} onChange={set("startsAt")} />
        <Field label={t("dealAdmin.endsAt")} type="datetime-local" value={form.endsAt} onChange={set("endsAt")} />
      </div>
      {errors.length > 0 ? <Muted>{errors.map((k) => t(`dealAdmin.errors.${k}`)).join(", ")}</Muted> : null}
      {create.isError ? <Muted>{errorMessage(create.error)}</Muted> : null}
      <div className="mt-3">
        <Button onClick={submit} disabled={create.isPending}>{t("dealAdmin.create")}</Button>
      </div>
    </Panel>
  );
}

function DealCard({ deal }: { deal: DealView }) {
  const qc = useQueryClient();
  const [item, setItem] = useState<DealItemForm>(EMPTY_ITEM);
  const [errors, setErrors] = useState<string[]>([]);
  const refresh = () => void qc.invalidateQueries({ queryKey: QUERY_KEY });
  const addItem = useMutation({
    mutationFn: (f: DealItemForm) => dealsApi.addItem(deal.id, toItemRequest(f)),
    onSuccess: () => {
      setItem(EMPTY_ITEM);
      refresh();
    },
  });
  const cancel = useMutation({ mutationFn: () => dealsApi.cancel(deal.id), onSuccess: refresh });
  const set = (k: keyof DealItemForm) => (e: ChangeEvent<HTMLInputElement>) => setItem({ ...item, [k]: e.target.value });
  const submit = () => {
    const problems = validateItemForm(item);
    setErrors(problems);
    if (problems.length === 0) addItem.mutate(item);
  };
  return (
    <Panel>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="font-medium text-white">{deal.title} · {deal.status}</p>
          <Muted>{new Date(deal.startsAt).toLocaleString()} → {new Date(deal.endsAt).toLocaleString()}</Muted>
        </div>
        <Button variant="ghost" onClick={() => cancel.mutate()} disabled={cancel.isPending || deal.status !== "SCHEDULED"}>
          {t("dealAdmin.cancel")}
        </Button>
      </div>
      <ul className="mt-3 flex flex-col gap-1">
        {deal.items.map((it) => (
          <li key={it.skuPublicId}>
            <Muted>
              {it.productTitle} · {it.dealPriceKrw.toLocaleString()} / {it.regularPriceKrw.toLocaleString()} · {t("dealAdmin.remaining", { remaining: it.remaining, cap: it.stockCap })} · {t("dealAdmin.perUser", { limit: it.perUserLimit })}
            </Muted>
          </li>
        ))}
      </ul>
      <div className="mt-3 grid grid-cols-4 items-end gap-3">
        <Field label={t("dealAdmin.skuId")} value={item.skuPublicId} onChange={set("skuPublicId")} />
        <Field label={t("dealAdmin.dealPrice")} inputMode="numeric" value={item.dealPrice} onChange={set("dealPrice")} />
        <Field label={t("dealAdmin.stockCap")} inputMode="numeric" value={item.stockCap} onChange={set("stockCap")} />
        <Field label={t("dealAdmin.perUserLimit")} inputMode="numeric" value={item.perUserLimit} onChange={set("perUserLimit")} />
      </div>
      {errors.length > 0 ? <Muted>{errors.map((k) => t(`dealAdmin.errors.${k}`)).join(", ")}</Muted> : null}
      {addItem.isError ? <Muted>{errorMessage(addItem.error)}</Muted> : null}
      <div className="mt-3">
        <Button variant="ghost" onClick={submit} disabled={addItem.isPending || deal.status !== "SCHEDULED"}>
          {t("dealAdmin.addItem")}
        </Button>
      </div>
    </Panel>
  );
}
