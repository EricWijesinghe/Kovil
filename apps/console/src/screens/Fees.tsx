import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { MonthCalendar } from "../ui/MonthCalendar";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import { useStepUp } from "../auth/StepUpModal";
import { withStepUp } from "../auth/stepUp";
import type { FeeVersion, PaymentFee, PaymentFeeMethod, PgContractRate } from "../api/types";
import { t } from "../i18n/useT";
import { ConfirmDialog } from "../ui/ConfirmDialog";
import { Gate } from "../ui/Gate";
import { Badge, Button, EmptyState, Failed, Field, Loading, Muted, PageTitle, Panel, TabBar } from "../ui/primitives";

/** Guard: a non-array payload is treated as no rows, never iterated (no `.map`/`.filter` on a non-array). */
const asRows = <T,>(value: unknown): T[] => (Array.isArray(value) ? (value as T[]) : []);
import {
  bpToPercent,
  currentBpOf,
  dateIsValid,
  earliestIncreaseDate,
  effectiveFromParam,
  isIncrease,
  percentToBp,
  pgRateText,
  readyLineKeys,
  type FeeHistoryRow,
} from "../fees/feeRules";

const MAX_COMMISSION_BP = 3000;
const MAX_PAYMENT_BP = 1000;
const PAYMENT_METHODS: readonly PaymentFeeMethod[] = ["OVERSEAS_CARD", "DOMESTIC_CARD", "BANK_TRANSFER"];
const COMMISSION_KEY = ["fee-commission"];
const PAYMENT_KEY = ["fee-payment-methods"];
const PG_RATE_KEY = ["fee-pg-contract-rate"];

type Tab = "commission" | "payment" | "history";

/** One editable fee line: a category, or a payment method. */
type FeeLine = {
  key: string;
  label: string;
  rows: FeeHistoryRow[];
  /** Rate a line without its own version uses (the default rate); null when none exists. */
  fallbackBp: number | null;
  maxBp: number;
  /** PG contract rate shown in the payment PG column; null renders "-". */
  pgRateBp?: number | null;
  save: (nextBp: number, effectiveFrom?: string) => Promise<unknown>;
};

export function FeesScreen() {
  return <Gate min="ADMIN">{() => <FeesView />}</Gate>;
}

function FeesView() {
  const [tab, setTab] = useState<Tab>("commission");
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
      <FeeLines lines={lines} />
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
  const q = useQuery({ queryKey: PAYMENT_KEY, queryFn: () => api.feePaymentMethods() });
  const pg = useQuery({ queryKey: PG_RATE_KEY, queryFn: () => api.feePgContractRate() });
  const [ready, setReady] = useState<Record<string, boolean>>({});
  const [openRequest, setOpenRequest] = useState<OpenRequest | undefined>(undefined);
  const reportReady = useCallback((key: string, ok: boolean) => setReady((prev) => (prev[key] === ok ? prev : { ...prev, [key]: ok })), []);
  const readyKeys = readyLineKeys(ready, PAYMENT_METHODS);
  if (q.isPending || pg.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;
  if (pg.isError) return <Failed message={errorMessage(pg.error)} retryLabel={t("c.retry")} onRetry={() => void pg.refetch()} />;

  const data = asRows<PaymentFee>(q.data);
  const pgRateBp: number | null = (pg.data as PgContractRate | undefined)?.rateBp ?? null;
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

  return (
    <>
      {data.length === 0 ? <EmptyState label={t("fees.empty")} /> : null}
      <FeeLines lines={lines} payment onReadyChange={reportReady} openRequest={openRequest} />
      <small className="mt-2 block text-dim">{t("fees.payNote")}</small>
      <div className="mt-4 flex flex-wrap items-center gap-3">
        <span className="flex-1" />
        <Button
          disabled={readyKeys.length === 0}
          onClick={() => {
            const key = readyKeys[0];
            if (key !== undefined) setOpenRequest((prev) => ({ key, n: (prev?.n ?? 0) + 1 }));
          }}
        >
          {t("fees.save")}
        </Button>
      </div>
      {modal}
    </>
  );
}

/** Opens the confirm of one row on request; the nonce makes each click a fresh request. */
type OpenRequest = { key: string; n: number };

function FeeLines({
  lines,
  payment = false,
  onReadyChange,
  openRequest,
}: {
  lines: FeeLine[];
  payment?: boolean;
  onReadyChange?: ((key: string, ready: boolean) => void) | undefined;
  openRequest?: OpenRequest | undefined;
}) {
  const now = new Date();
  return (
    <Panel className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead>
          <tr className="text-left text-dim">
            <th scope="col">{payment ? t("fees.col.method") : t("fees.col.category")}</th>
            {payment ? <th scope="col" className="text-right">{t("fees.col.pgRate")}</th> : null}
            <th scope="col" className="text-right">{payment ? t("fees.col.charged") : t("fees.col.current")}</th>
            <th scope="col" className="text-right">{t("fees.col.next")}</th>
            <th scope="col">{t("fees.col.date")}</th>
            <th scope="col">{t("fees.col.status")}</th>
            <th scope="col" />
          </tr>
        </thead>
        <tbody>
          {lines.map((line) => (
            <FeeLineRow key={line.key} line={line} now={now} payment={payment} onReadyChange={onReadyChange} openRequest={openRequest} />
          ))}
        </tbody>
      </table>
      {payment ? null : <small className="mt-3 block text-[13px] text-dim">{t("fees.orderTimeNote")}</small>}
    </Panel>
  );
}

function FeeLineRow({
  line,
  now,
  payment,
  onReadyChange,
  openRequest,
}: {
  line: FeeLine;
  now: Date;
  payment: boolean;
  onReadyChange?: ((key: string, ready: boolean) => void) | undefined;
  openRequest?: OpenRequest | undefined;
}) {
  const known = line.rows.some((r) => !r.pending) || line.fallbackBp !== null;
  const current = currentBpOf(line.rows, line.fallbackBp ?? 0);
  const pending = line.rows.find((r) => r.pending);
  const [input, setInput] = useState("");
  const [date, setDate] = useState("");
  const [confirming, setConfirming] = useState(false);
  const handled = useRef(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string>();
  const nextBp = percentToBp(input, line.maxBp);
  const increase = nextBp !== null && known && isIncrease(current, nextBp);
  const canSave = known && nextBp !== null && nextBp !== current && !pending && dateIsValid(current, nextBp, date, now);

  useEffect(() => {
    onReadyChange?.(line.key, canSave);
  }, [line.key, canSave, onReadyChange]);

  useEffect(() => {
    if (openRequest && openRequest.key === line.key && openRequest.n !== handled.current && canSave) {
      handled.current = openRequest.n;
      setConfirming(true);
    }
  }, [openRequest, line.key, canSave]);

  const submit = async () => {
    if (nextBp === null) return;
    setBusy(true);
    setError(undefined);
    try {
      await line.save(nextBp, increase ? effectiveFromParam(date) : undefined);
      setInput("");
      setDate("");
      setConfirming(false);
    } catch (e) {
      setError(errorMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <tr className="align-middle">
        <td className="min-w-40 font-medium">{line.label}</td>
        {payment ? <td className="text-right tabular-nums">{pgRateText(line.pgRateBp ?? null)}</td> : null}
        <td className="text-right tabular-nums">{known ? `${bpToPercent(current)} %` : "—"}</td>
        <td className="text-right">
          <input
            type="number"
            inputMode="decimal"
            min={0}
            step={0.1}
            aria-label={t("fees.newRate")}
            value={input}
            disabled={Boolean(pending)}
            onChange={(e) => setInput(e.target.value)}
            className="w-24 rounded bg-black/[0.05] p-2 tabular-nums"
          />
        </td>
        <td>
          {increase ? (
            <details className="relative">
              <summary className="cursor-pointer rounded bg-black/[0.05] p-2 tabular-nums">{date || t("fees.pickDate")}</summary>
              <div className="absolute z-10 mt-1">
                <MonthCalendar label={t("fees.effectiveDate")} min={earliestIncreaseDate(now)} value={date} onChange={setDate} />
              </div>
            </details>
          ) : (
            <span className="text-dim">{t("fees.now")}</span>
          )}
        </td>
        <td>
          {pending ? <Badge label={t("fees.pending", { percent: bpToPercent(pending.rateBp), date: pending.effectiveFrom.slice(0, 10) })} /> : <Badge label={t("fees.active")} />}
        </td>
        <td>
          <Button disabled={!canSave || busy} onClick={() => setConfirming(true)}>{t("fees.save")}</Button>
        </td>
      </tr>
      {confirming && nextBp !== null
        ? createPortal(
            <ConfirmDialog title={t("fees.confirmTitle")} confirmLabel={t("fees.confirm")} busy={busy} onConfirm={() => void submit()} onCancel={() => setConfirming(false)}>
              <table className="w-full text-sm">
                <thead>
                  <tr className="text-left text-dim">
                    <th scope="col">{t("fees.col.category")}</th>
                    <th scope="col">{t("fees.col.change")}</th>
                    <th scope="col">{t("fees.col.date")}</th>
                  </tr>
                </thead>
                <tbody>
                  <tr>
                    <td>{line.label}</td>
                    <td className="tabular-nums">{bpToPercent(current)} % → {bpToPercent(nextBp)} %</td>
                    <td>{increase ? date : t("fees.now")}</td>
                  </tr>
                </tbody>
              </table>
              <div className="rounded-lg bg-danger/5 p-3 text-sm">
                <p className="font-semibold">{t("fees.noticePreview")}</p>
                <p className="mt-1">
                  {t("fees.notice", { name: line.label, from: bpToPercent(current), to: bpToPercent(nextBp), date: increase ? date : t("fees.now") })}
                </p>
              </div>
              <p className="text-sm text-dim">{t("fees.sellerNotice")}</p>
              {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
            </ConfirmDialog>,
            document.body,
          )
        : null}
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
