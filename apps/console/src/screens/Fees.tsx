import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { api } from "../api/instance";
import { errorMessage } from "../api/errors";
import type { FeeVersion, PaymentFee, PaymentFeeMethod } from "../api/types";
import { t } from "../i18n/useT";
import { Gate } from "../ui/Gate";
import { Badge, Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import {
  bpToPercent,
  currentBpOf,
  dateIsValid,
  earliestIncreaseDate,
  effectiveFromParam,
  isIncrease,
  percentToBp,
  type FeeHistoryRow,
} from "../fees/feeRules";

const MAX_COMMISSION_BP = 3000;
const MAX_PAYMENT_BP = 1000;
const PAYMENT_METHODS: readonly PaymentFeeMethod[] = ["OVERSEAS_CARD", "DOMESTIC_CARD", "BANK_TRANSFER"];
const COMMISSION_KEY = ["fee-commission"];
const PAYMENT_KEY = ["fee-payment-methods"];

type Tab = "commission" | "payment";

/** One editable fee line: a category, or a payment method. */
type FeeLine = {
  key: string;
  label: string;
  rows: FeeHistoryRow[];
  fallbackBp: number;
  maxBp: number;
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
      <div role="tablist" className="mb-4 flex flex-wrap gap-2">
        {(["commission", "payment"] as const).map((k) => (
          <Button key={k} variant={k === tab ? "primary" : "ghost"} aria-pressed={k === tab} onClick={() => setTab(k)}>
            {t(`fees.tab.${k}`)}
          </Button>
        ))}
      </div>
      {tab === "commission" ? <CommissionPanel /> : <PaymentPanel />}
    </>
  );
}

const rowsFor = (data: FeeVersion[], categoryId: number | null): FeeHistoryRow[] =>
  data.filter((r) => r.categoryId === categoryId);

function CommissionPanel() {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: COMMISSION_KEY, queryFn: () => api.feeCommission() });
  const [extra, setExtra] = useState<number[]>([]);
  const [newId, setNewId] = useState("");
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;

  const data = q.data;
  const fallbackBp = currentBpOf(rowsFor(data, null), 0);
  const keys: (number | null)[] = [null, ...new Set([...data.map((r) => r.categoryId), ...extra].filter((id): id is number => id !== null))];
  const lines: FeeLine[] = keys.map((key) => ({
    key: String(key),
    label: key === null ? t("fees.defaultRate") : t("fees.categoryLabel", { id: key }),
    rows: rowsFor(data, key),
    fallbackBp,
    maxBp: MAX_COMMISSION_BP,
    save: async (bp, effectiveFrom) => {
      await api.changeCommissionFee({ categoryId: key, rateBp: bp, effectiveFrom });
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
      <FeeLines lines={lines} />
      <Panel className="mt-4 flex flex-wrap items-end gap-3">
        <Field label={t("fees.categoryId")} inputMode="numeric" value={newId} onChange={(e) => setNewId(e.target.value)} />
        <Button variant="ghost" onClick={addCategory}>{t("fees.addCategory")}</Button>
      </Panel>
      <HistoryPanel
        items={data.map((r) => ({
          key: r.id,
          label: r.categoryId === null ? t("fees.defaultRate") : t("fees.categoryLabel", { id: r.categoryId }),
          version: r.version,
          rateBp: r.rateBp,
          effectiveFrom: r.effectiveFrom,
          pending: r.pending,
          changedBy: r.changedBy,
          changedAt: r.changedAt,
        }))}
      />
    </>
  );
}

function PaymentPanel() {
  const qc = useQueryClient();
  const q = useQuery({ queryKey: PAYMENT_KEY, queryFn: () => api.feePaymentMethods() });
  if (q.isPending) return <Loading label={t("c.loading")} />;
  if (q.isError) return <Failed message={errorMessage(q.error)} retryLabel={t("c.retry")} onRetry={() => void q.refetch()} />;

  const data: PaymentFee[] = q.data;
  const lines: FeeLine[] = PAYMENT_METHODS.map((method) => ({
    key: method,
    label: t(`fees.method.${method}`),
    rows: data
      .filter((r) => r.method === method)
      .map((r) => ({ categoryId: null, rateBp: r.rateBp, effectiveFrom: r.effectiveFrom, pending: r.pending })),
    fallbackBp: 0,
    maxBp: MAX_PAYMENT_BP,
    save: async (bp, effectiveFrom) => {
      await api.changePaymentFee({ method, rateBp: bp, effectiveFrom });
      await qc.invalidateQueries({ queryKey: PAYMENT_KEY });
    },
  }));

  return (
    <>
      <FeeLines lines={lines} />
      <HistoryPanel
        items={data.map((r) => ({
          key: r.id,
          label: t(`fees.method.${r.method}`),
          version: r.version,
          rateBp: r.rateBp,
          effectiveFrom: r.effectiveFrom,
          pending: r.pending,
          changedBy: r.changedBy,
          changedAt: r.changedAt,
        }))}
      />
      <Muted>{t("fees.payNote")}</Muted>
      <Muted>{t("fees.payDeduct")}</Muted>
    </>
  );
}

function FeeLines({ lines }: { lines: FeeLine[] }) {
  const now = new Date();
  return (
    <ul className="flex flex-col gap-3">
      {lines.map((line) => (
        <FeeLineRow key={line.key} line={line} now={now} />
      ))}
    </ul>
  );
}

function FeeLineRow({ line, now }: { line: FeeLine; now: Date }) {
  const current = currentBpOf(line.rows, line.fallbackBp);
  const pending = line.rows.find((r) => r.pending);
  const [input, setInput] = useState("");
  const [date, setDate] = useState("");
  const [confirming, setConfirming] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string>();
  const nextBp = percentToBp(input, line.maxBp);
  const increase = nextBp !== null && isIncrease(current, nextBp);
  const canSave = nextBp !== null && nextBp !== current && !pending && dateIsValid(current, nextBp, date, now);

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
    <li>
      <Panel className="flex flex-col gap-3">
        <div className="flex flex-wrap items-center gap-3">
          <span className="min-w-40 font-medium">{line.label}</span>
          <span className="tabular-nums">{t("fees.current")}: {bpToPercent(current)} %</span>
          {pending ? <Badge label={t("fees.pending", { percent: bpToPercent(pending.rateBp), date: pending.effectiveFrom.slice(0, 10) })} /> : null}
        </div>
        <div className="flex flex-wrap items-end gap-3">
          <Field
            label={t("fees.newRate")}
            type="number"
            inputMode="decimal"
            min={0}
            step={0.1}
            value={input}
            disabled={Boolean(pending)}
            onChange={(e) => setInput(e.target.value)}
          />
          {increase ? (
            <Field
              label={t("fees.effectiveDate")}
              type="date"
              min={earliestIncreaseDate(now)}
              value={date}
              hint={t("fees.noticeHint")}
              onChange={(e) => setDate(e.target.value)}
            />
          ) : null}
          <Button disabled={!canSave || busy} onClick={() => setConfirming(true)}>{t("fees.save")}</Button>
        </div>
        {confirming && nextBp !== null ? (
          <div className="flex flex-col gap-3 rounded-sm border border-line p-3">
            <table className="w-full text-sm tabular-nums">
              <thead>
                <tr className="text-start">
                  <th scope="col" className="text-start font-medium">{t("fees.col.item")}</th>
                  <th scope="col" className="text-start font-medium">{t("fees.col.change")}</th>
                  <th scope="col" className="text-start font-medium">{t("fees.col.effective")}</th>
                </tr>
              </thead>
              <tbody>
                <tr>
                  <td>{line.label}</td>
                  <td>{bpToPercent(current)} % → {bpToPercent(nextBp)} %</td>
                  <td>{increase ? date : t("fees.now")}</td>
                </tr>
              </tbody>
            </table>
            <div>
              <p className="text-xs font-medium">{t("fees.previewTitle")}</p>
              <p className="text-sm">
                {t("fees.notice", {
                  name: line.label,
                  from: bpToPercent(current),
                  to: bpToPercent(nextBp),
                  date: increase ? date : t("fees.now"),
                })}
              </p>
            </div>
            <div className="flex flex-wrap items-center gap-3">
              <Button variant="ghost" onClick={() => setConfirming(false)}>{t("fees.cancel")}</Button>
              <Button variant="trust" disabled={busy} onClick={() => void submit()}>{t("fees.confirm")}</Button>
            </div>
          </div>
        ) : null}
        {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
      </Panel>
    </li>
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
            {h.changedBy !== null ? <span className="ms-2">{t("fees.changedBy", { id: h.changedBy })}</span> : null}
            {h.changedAt !== null ? <span className="ms-2">{t("fees.changedOn", { date: h.changedAt.slice(0, 10) })}</span> : null}
            {h.pending ? <span className="ms-2">{t("fees.scheduled")}</span> : null}
          </li>
        ))}
      </ul>
    </Panel>
  );
}
