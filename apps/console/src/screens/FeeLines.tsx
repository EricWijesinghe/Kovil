import { useState } from "react";
import { errorMessage } from "../api/errors";
import {
  bpToPercent,
  currentBpOf,
  pgRateText,
  dateIsValid,
  earliestIncreaseDate,
  effectiveFromParam,
  isIncrease,
  percentToBp,
  type FeeHistoryRow,
} from "../fees/feeRules";
import { t } from "../i18n/useT";
import { Badge, Button, Panel } from "../ui/primitives";

/** One editable fee line: a category, or a payment method. */
export type FeeLine = {
  key: string;
  label: string;
  rows: FeeHistoryRow[];
  /** Rate a line without its own version uses (the default rate); null when none exists. */
  fallbackBp: number | null;
  /** PG contract rate shown in the PG column; null renders "-". Only payment-method lines set it. */
  pgRateBp?: number | null;
  maxBp: number;
  save: (nextBp: number, effectiveFrom?: string) => Promise<unknown>;
};

/** Unsaved edit of one line: typed percent, chosen date, and whether the inline confirm is open. */
export type Draft = { input: string; date: string; confirming: boolean };
export const EMPTY_DRAFT: Draft = { input: "", date: "", confirming: false };
export type LineDrafts = { drafts: Record<string, Draft>; patch: (key: string, change: Partial<Draft>) => void };

export type LinePlan = {
  known: boolean;
  current: number;
  nextBp: number | null;
  increase: boolean;
  canSave: boolean;
  pending: FeeHistoryRow | undefined;
};

/** Derives what a draft would do to a line: the rate it sets, whether it is an increase, and whether it may be saved. */
export const planLine = (line: FeeLine, draft: Draft, now: Date): LinePlan => {
  const known = line.rows.some((r) => !r.pending) || line.fallbackBp !== null;
  const current = currentBpOf(line.rows, line.fallbackBp ?? 0);
  const pending = line.rows.find((r) => r.pending);
  const nextBp = percentToBp(draft.input, line.maxBp);
  const increase = nextBp !== null && known && isIncrease(current, nextBp);
  const canSave = known && nextBp !== null && nextBp !== current && !pending && dateIsValid(current, nextBp, draft.date, now);
  return { known, current, nextBp, increase, canSave, pending };
};

/** Drafts for every line of one table, held above the table so a footer action can reach them. */
export function useLineDrafts(): LineDrafts {
  const [drafts, setDrafts] = useState<Record<string, Draft>>({});
  const patch = (key: string, change: Partial<Draft>) =>
    setDrafts((prev) => ({ ...prev, [key]: { ...(prev[key] ?? EMPTY_DRAFT), ...change } }));
  return { drafts, patch };
}

/** Payment-method table heads. Set only on the 결제수수료 tab: no per-row status or save, the bottom bar saves. */
export type PaymentHeads = { categoryHead: string; pgHead: string };

export function FeeLines({ lines, currentHead, payment, edit }: { lines: FeeLine[]; currentHead: string; payment?: PaymentHeads; edit: LineDrafts }) {
  const now = new Date();
  return (
    <Panel className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead>
          <tr className="text-left text-dim">
            <th scope="col">{payment?.categoryHead ?? t("fees.col.category")}</th>
            {payment ? <th scope="col" className="text-right">{payment.pgHead}</th> : null}
            <th scope="col" className="text-right">{currentHead}</th>
            <th scope="col" className="text-right">{t("fees.col.next")}</th>
            <th scope="col">{t("fees.col.date")}</th>
            {payment ? null : <th scope="col">{t("fees.col.status")}</th>}
            {payment ? null : <th scope="col" />}
          </tr>
        </thead>
        <tbody>
          {lines.map((line) => (
            <FeeLineRow key={line.key} line={line} now={now} edit={edit} payment={Boolean(payment)} />
          ))}
        </tbody>
      </table>
    </Panel>
  );
}

function FeeLineRow({ line, now, edit, payment }: { line: FeeLine; now: Date; edit: LineDrafts; payment: boolean }) {
  const draft = edit.drafts[line.key] ?? EMPTY_DRAFT;
  const plan = planLine(line, draft, now);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string>();

  const submit = async () => {
    if (plan.nextBp === null) return;
    setBusy(true);
    setError(undefined);
    try {
      await line.save(plan.nextBp, plan.increase ? effectiveFromParam(draft.date) : undefined);
      edit.patch(line.key, EMPTY_DRAFT);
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
        <td className="text-right tabular-nums">{plan.known ? `${bpToPercent(plan.current)} %` : "—"}</td>
        <td className="text-right">
          <input
            type="number"
            inputMode="decimal"
            min={0}
            step={0.1}
            aria-label={t("fees.newRate")}
            value={draft.input}
            disabled={Boolean(plan.pending)}
            onChange={(e) => edit.patch(line.key, { input: e.target.value })}
            className="w-24 rounded border border-dashed border-black/25 bg-transparent p-2 text-right tabular-nums"
          />
          <span className="ms-1 text-dim">%</span>
        </td>
        <td>
          {plan.increase ? (
            <input
              type="date"
              aria-label={t("fees.effectiveDate")}
              min={earliestIncreaseDate(now)}
              value={draft.date}
              onChange={(e) => edit.patch(line.key, { date: e.target.value })}
              className="rounded bg-black/[0.05] p-2"
            />
          ) : (
            <span className="text-dim">{plan.nextBp === null || plan.nextBp === plan.current ? "—" : t("fees.now")}</span>
          )}
        </td>
        {payment ? null : (
          <td>
            {plan.pending ? <Badge label={t("fees.pending", { percent: bpToPercent(plan.pending.rateBp), date: plan.pending.effectiveFrom.slice(0, 10) })} /> : <Badge label={t("fees.active")} />}
          </td>
        )}
        {payment ? null : (
          <td>
            <Button disabled={!plan.canSave || busy} onClick={() => edit.patch(line.key, { confirming: true })}>{t("fees.save")}</Button>
          </td>
        )}
      </tr>
      {draft.confirming && plan.nextBp !== null ? (
        <tr>
          <td colSpan={payment ? 5 : 6}>
            <div className="flex flex-wrap items-center gap-3">
              <p className="text-sm">
                {t("fees.notice", {
                  name: line.label,
                  from: bpToPercent(plan.current),
                  to: bpToPercent(plan.nextBp),
                  date: plan.increase ? draft.date : t("fees.now"),
                })}
              </p>
              <p className="text-sm text-dim">{t("fees.sellerNotice")}</p>
              <Button variant="ghost" onClick={() => edit.patch(line.key, { confirming: false })}>{t("fees.cancel")}</Button>
              <Button variant="trust" disabled={busy} onClick={() => void submit()}>{t("fees.confirm")}</Button>
            </div>
            {error ? <p role="alert" className="text-sm text-danger">{error}</p> : null}
          </td>
        </tr>
      ) : null}
    </>
  );
}
