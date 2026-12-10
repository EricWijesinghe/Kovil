import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useSearch } from "@tanstack/react-router";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp } from "../auth/stepUp";
import type { FeeVersion, PaymentFee, PaymentFeeMethod } from "../api/types";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Button, EmptyState, Failed, Field, Loading, Muted, PageTitle, Panel, TabBar } from "../ui/primitives";
import { bpToPercent, type FeeHistoryRow } from "../fees/feeRules";
import { EMPTY_DRAFT, FeeLines, planLine, useLineDrafts, type FeeLine } from "./FeeLines";

/** Guard: a non-array payload is treated as no rows, never iterated (no `.map`/`.filter` on a non-array). */
const asRows = <T,>(value: unknown): T[] => (Array.isArray(value) ? (value as T[]) : []);

const MAX_COMMISSION_BP = 3000;
const MAX_PAYMENT_BP = 1000;
const PAYMENT_METHODS: readonly PaymentFeeMethod[] = ["OVERSEAS_CARD", "DOMESTIC_CARD", "BANK_TRANSFER"];
const COMMISSION_KEY = ["fee-commission"];
const PAYMENT_KEY = ["fee-payment-methods"];
const PG_RATE_KEY = ["fee-pg-contract-rate"];

type Tab = "commission" | "payment" | "history";

export function FeesScreen() {
  return <Gate min="ADMIN">{() => <FeesView />}</Gate>;
}

function FeesView() {
  const requested = (useSearch({ strict: false }) as { tab?: string }).tab;
  const [tab, setTab] = useState<Tab>(requested === "payment" ? "payment" : "commission");
  return (
    <>
      <PageTitle>{t("fees.title")}</PageTitle>
      <TabBar label={t("fees.title")} value={tab} onChange={setTab}
        items={(["commission", "payment", "history"] as const).map((k) => ({ key: k, text: t(`fees.tab.${k}`) }))} />
      {tab === "commission" ? <CommissionPanel /> : null}
      {tab === "payment" ? <PaymentPanel /> : null}
      {tab === "history" ? <HistoryTab /> : null}
    </>
  );
}

const rowsFor = (data: FeeVersion[], categoryId: number | null): FeeHistoryRow[] =>
  data.filter((r) => r.categoryId === categoryId);

function CommissionPanel() {
  const qc = useQueryClient();
  const { prompt } = useStepUp();
  const edit = useLineDrafts();
  const q = useQuery({ queryKey: COMMISSION_KEY, queryFn: () => api.feeCommission() });
  const [extra, setExtra] = useState<number[]>([]);
  const [newId, setNewId] = useState("");
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;

  const data = asRows<FeeVersion>(q.data);
  const fallbackBp = rowsFor(data, null).find((r) => !r.pending)?.rateBp ?? null;
  const keys: (number | null)[] = [null, ...new Set([...data.map((r) => r.categoryId), ...extra].filter((id): id is number => id !== null))];
  const slugOf = (key: number | null): string | null => data.find((r) => r.categoryId === key)?.categorySlug ?? null;
  const lines: FeeLine[] = keys.map((key) => ({
    key: String(key),
    label: key === null ? t("fees.defaultRate") : categoryName(slugOf(key), key),
    rows: rowsFor(data, key),
    fallbackBp,
    maxBp: MAX_COMMISSION_BP,
    save: async (bp, effectiveFrom) => {
      await withStepUp((token) => api.changeCommissionFee({ categoryId: key, rateBp: bp, effectiveFrom }, token), prompt, api.stepUp);
      await qc.invalidateQueries({ queryKey: COMMISSION_KEY });
    },
  }));
  const addCategory = () => {
    const id = Number(newId);
    if (!Number.isInteger(id) || id <= 0 || keys.includes(id)) return;
    setExtra([...extra, id]);
    setNewId("");
  };

  return (
    <>
      {data.length === 0 ? <EmptyState label={t("fees.empty")} /> : null}
      <FeeLines lines={lines} currentHead={t("fees.col.current")} edit={edit} />
      <Panel className="mt-4 flex flex-wrap items-end gap-3">
        <Field label={t("fees.categoryId")} inputMode="numeric" value={newId} onChange={(e) => setNewId(e.target.value)} />
        <Button variant="ghost" onClick={addCategory}>{t("fees.addCategory")}</Button>
      </Panel>
    </>
  );
}

function HistoryTab() {
  const commission = useQuery({ queryKey: COMMISSION_KEY, queryFn: () => api.feeCommission() });
  const payment = useQuery({ queryKey: PAYMENT_KEY, queryFn: () => api.feePaymentMethods() });
  if (commission.isPending || payment.isPending) return <Loading label={t("c.loading")} />;
  if (commission.isError) return <Failed message={errorMessage(commission.error)} retryLabel={t("c.retry")} onRetry={() => void commission.refetch()} />;
  if (payment.isError) return <Failed message={errorMessage(payment.error)} retryLabel={t("c.retry")} onRetry={() => void payment.refetch()} />;
  return (
    <HistoryPanel
      items={[
        ...asRows<FeeVersion>(commission.data).map((r) => ({
          key: `c-${r.id}`,
          label: r.categoryId === null ? t("fees.defaultRate") : categoryName(r.categorySlug, r.categoryId),
          version: r.version,
          rateBp: r.rateBp,
          effectiveFrom: r.effectiveFrom,
          pending: r.pending,
          changedBy: r.changedBy,
          changedAt: r.changedAt,
        })),
        ...asRows<PaymentFee>(payment.data).map((r) => ({
          key: `p-${r.id}`,
          label: t(`fees.method.${r.method}`),
          version: r.version,
          rateBp: r.rateBp,
          effectiveFrom: r.effectiveFrom,
          pending: r.pending,
          changedBy: r.changedBy,
          changedAt: r.changedAt,
        })),
      ]}
    />
  );
}

/** Named category from its slug (shop.cat.*), numeric id only when the slug is unknown. */
const categoryName = (slug: string | null, id: number): string => (slug ? t(`shop.cat.${slug}`) : t("fees.categoryLabel", { id }));

function PaymentPanel() {
  const qc = useQueryClient();
  const { prompt, modal } = useStepUp();
  const edit = useLineDrafts();
  const q = useQuery({ queryKey: PAYMENT_KEY, queryFn: () => api.feePaymentMethods() });
  const pg = useQuery({ queryKey: PG_RATE_KEY, queryFn: () => api.feePgContractRate() });
  if (q.isPending || pg.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (pg.isError) return <Failed message={errorMessage(pg.error)} retryLabel={t("c.retry")} onRetry={() => void pg.refetch()} />;

  const data = asRows<PaymentFee>(q.data);
  const pgRateBp = pg.data?.rateBp ?? null;
  const lines: FeeLine[] = PAYMENT_METHODS.map((method) => ({
    key: method,
    label: t(`fees.method.${method}`),
    rows: data
      .filter((r) => r.method === method)
      .map((r) => ({ categoryId: null, rateBp: r.rateBp, effectiveFrom: r.effectiveFrom, pending: r.pending })),
    fallbackBp: null,
    pgRateBp,
    maxBp: MAX_PAYMENT_BP,
    save: async (bp, effectiveFrom) => {
      await withStepUp((token) => api.changePaymentFee({ method, rateBp: bp, effectiveFrom }, token), prompt, api.stepUp);
      await qc.invalidateQueries({ queryKey: PAYMENT_KEY });
    },
  }));
  const now = new Date();
  const ready = lines.filter((line) => planLine(line, edit.drafts[line.key] ?? EMPTY_DRAFT, now).canSave);
  const openConfirms = () => ready.forEach((line) => edit.patch(line.key, { confirming: true }));

  return (
    <>
      {data.length === 0 ? <EmptyState label={t("fees.empty")} /> : null}
      <FeeLines lines={lines} currentHead={t("fees.col.charged")} payment={{ categoryHead: t("fees.col.method"), pgHead: t("fees.col.pgRate") }} edit={edit} />
      <small className="mt-2 block text-dim">{t("fees.payNote")}</small>
      <div className="mt-4 flex flex-wrap items-center gap-3">
        <span className="flex-1" />
        <Button disabled={ready.length === 0} onClick={openConfirms}>{t("fees.save")}</Button>
      </div>
      {modal}
    </>
  );
}

type HistoryItem = {
  key: string;
  label: string;
  version: number;
  rateBp: number;
  effectiveFrom: string;
  pending: boolean;
  changedBy: number | null;
  changedAt: string | null;
};

function HistoryPanel({ items }: { items: HistoryItem[] }) {
  return (
    <Panel className="mt-6 flex flex-col gap-2">
      <h2 className="text-lg font-medium">{t("fees.history")}</h2>
      {items.length === 0 ? <Muted>{t("fees.historyEmpty")}</Muted> : null}
      <ul className="flex flex-col gap-1 text-sm tabular-nums">
        {items.map((h) => (
          <li key={h.key}>
            {h.label} · v{h.version} · {bpToPercent(h.rateBp)} % · {h.effectiveFrom.slice(0, 10)}
            {h.pending ? <span className="ms-2">{t("fees.scheduled")}</span> : null}
            {h.changedBy !== null ? <span className="ms-2">{t("fees.changedBy", { id: h.changedBy })}</span> : null}
            {h.changedAt !== null ? <span className="ms-2">{t("fees.changedOn", { date: h.changedAt.slice(0, 10) })}</span> : null}
          </li>
        ))}
      </ul>
    </Panel>
  );
}
