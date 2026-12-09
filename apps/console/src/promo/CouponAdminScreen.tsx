import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { type ChangeEvent, useState } from "react";
import { type CouponView, type CreatedCoupon } from "../api/promo";
import { errorMessage } from "../api/errors";
import { Gate } from "../ui/Gate";
import { Button, Failed, Field, Loading, Muted, PageTitle, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { type CouponForm, endsAtFromStart, parseUserIds, toCreateRequest, validateCouponForm } from "./couponRules";
import { PROMO_QUERY_KEY as QUERY_KEY, promoApi } from "./promoClient";
import { SellerCouponReview } from "./SellerCouponReview";

type CouponTab = "all" | "seller";
const RELATIVE_VALIDITY_DAYS = 30;
const EMPTY_FORM: CouponForm = {
  name: "", code: "", funding: "PLATFORM", sellerUserId: "", kind: "FIXED", value: "", percent: "", cap: "",
  minSpend: "", startsAt: "", endsAt: "", perUserLimit: "", totalQuota: "",
};

/** Coupon administration: define coupons, pause or resume, and auto-issue to users. */
export function CouponAdminScreen() {
  return <Gate min="ADMIN">{() => <CouponAdmin />}</Gate>;
}

function CouponAdmin() {
  const list = useQuery({ queryKey: QUERY_KEY, queryFn: () => promoApi.list() });
  const [created, setCreated] = useState<CreatedCoupon | null>(null);
  const [tab, setTab] = useState<CouponTab>("all");
  return (
    <>
      <PageTitle>{t("promo.admin.title")}</PageTitle>
      <div className="mb-4 flex gap-2">
        <Button variant={tab === "all" ? "primary" : "ghost"} onClick={() => setTab("all")}>{t("promo.review.tabAll")}</Button>
        <Button variant={tab === "seller" ? "primary" : "ghost"} onClick={() => setTab("seller")}>{t("promo.review.tabSeller")}</Button>
      </div>
      {tab === "seller" ? <SellerCouponReview /> : null}
      {tab === "all" ? (
        <div className="flex flex-col gap-4">
          <CouponCreateForm onCreated={setCreated} />
          {created ? <Muted>{t("promo.admin.generatedCode", { code: created.code })}</Muted> : null}
          {list.isPending ? <Loading label={t("c.loading")} /> : null}
          {list.isError ? <Failed message={errorMessage(list.error)} retryLabel={t("c.retry")} onRetry={() => void list.refetch()} /> : null}
          {list.data?.length === 0 ? <Muted>{t("promo.admin.empty")}</Muted> : null}
          {list.data?.map((c) => <CouponRow key={c.id} coupon={c} />)}
        </div>
      ) : null}
    </>
  );
}

function CouponCreateForm({ onCreated }: { onCreated: (c: CreatedCoupon) => void }) {
  const qc = useQueryClient();
  const [form, setForm] = useState<CouponForm>(EMPTY_FORM);
  const [errors, setErrors] = useState<string[]>([]);
  const [relative, setRelative] = useState(false);
  const create = useMutation({
    mutationFn: (f: CouponForm) => promoApi.create(toCreateRequest(f)),
    onSuccess: (res) => {
      onCreated(res);
      setForm(EMPTY_FORM);
      void qc.invalidateQueries({ queryKey: QUERY_KEY });
    },
  });
  const set = (k: keyof CouponForm) => (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) =>
    setForm({ ...form, [k]: e.target.value });
  const submit = () => {
    const effective = relative ? { ...form, endsAt: endsAtFromStart(form.startsAt, RELATIVE_VALIDITY_DAYS) } : form;
    const problems = validateCouponForm(effective);
    setErrors(problems);
    if (problems.length === 0) create.mutate(effective);
  };
  return (
    <Panel>
      <div className="grid grid-cols-2 gap-3">
        <Field label={t("promo.admin.name")} value={form.name} onChange={set("name")} />
        <Field label={t("promo.admin.code")} value={form.code} onChange={set("code")} />
        <label className="flex flex-col gap-1.5 text-sm">
          <span className="font-medium text-ink">{t("promo.admin.funding")}</span>
          {/* Admin-issued coupons are always Kovil-funded (A-11); seller coupons are reviewed on the seller tab. */}
          <select className="glass min-h-11 px-3 text-ink" value="PLATFORM" disabled>
            <option value="PLATFORM">{t("promo.admin.fundingPlatform")}</option>
          </select>
        </label>
        <label className="flex flex-col gap-1.5 text-sm">
          <span className="font-medium text-ink">{t("promo.admin.kind")}</span>
          <select className="glass min-h-11 px-3 text-ink" value={form.kind} onChange={set("kind")}>
            <option value="FIXED">{t("promo.admin.kindFixed")}</option>
            <option value="PERCENT">{t("promo.admin.kindPercent")}</option>
          </select>
        </label>
        {form.kind === "FIXED" ? <Field label={t("promo.admin.value")} inputMode="numeric" value={form.value} onChange={set("value")} /> : null}
        {form.kind === "PERCENT" ? <Field label={t("promo.admin.percent")} inputMode="numeric" value={form.percent} onChange={set("percent")} /> : null}
        {form.kind === "PERCENT" ? <Field label={t("promo.admin.cap")} inputMode="numeric" value={form.cap} onChange={set("cap")} /> : null}
        <Field label={t("promo.admin.minSpend")} inputMode="numeric" value={form.minSpend} onChange={set("minSpend")} />
        <Field label={t("promo.admin.startsAt")} type="datetime-local" value={form.startsAt} onChange={set("startsAt")} />
        <label className="flex flex-col gap-1.5 text-sm">
          <span className="font-medium text-ink">{t("promo.admin.relativeValidity")}</span>
          <input type="checkbox" className="size-5" checked={relative} onChange={(e) => setRelative(e.target.checked)} />
          <Muted>{t("promo.admin.relativeHint", { days: RELATIVE_VALIDITY_DAYS })}</Muted>
        </label>
        {relative ? null : <Field label={t("promo.admin.endsAt")} type="datetime-local" value={form.endsAt} onChange={set("endsAt")} />}
        <Field label={t("promo.admin.perUserLimit")} inputMode="numeric" value={form.perUserLimit} onChange={set("perUserLimit")} />
        <Field label={t("promo.admin.totalQuota")} inputMode="numeric" value={form.totalQuota} onChange={set("totalQuota")} />
      </div>
      {errors.length > 0 ? <Muted>{errors.map((k) => t(`promo.admin.error.${k}`)).join(", ")}</Muted> : null}
      {create.isError ? <Muted>{errorMessage(create.error)}</Muted> : null}
      <div className="mt-3">
        <Button onClick={submit} disabled={create.isPending}>{t("promo.admin.create")}</Button>
      </div>
    </Panel>
  );
}

function CouponRow({ coupon }: { coupon: CouponView }) {
  const qc = useQueryClient();
  const [userIds, setUserIds] = useState("");
  const [note, setNote] = useState<string | null>(null);
  const refresh = () => void qc.invalidateQueries({ queryKey: QUERY_KEY });
  const toggle = useMutation({
    mutationFn: () => promoApi.setStatus(coupon.id, coupon.status === "ACTIVE" ? "PAUSED" : "ACTIVE"),
    onSuccess: refresh,
  });
  const issue = useMutation({
    mutationFn: (ids: number[]) => promoApi.issue(coupon.id, ids),
    onSuccess: (res) => setNote(t("promo.admin.issued", { count: res.issued })),
  });
  const ids = parseUserIds(userIds);
  return (
    <Panel>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="font-medium text-ink">{coupon.name} · {t(`promo.admin.fundingLabel.${coupon.funding}`)} · {t(`promo.admin.kindLabel.${coupon.kind}`)}</p>
          <Muted>{t("promo.admin.redeemed", { used: coupon.redeemedCount, quota: coupon.totalQuota ?? "∞" })} · {coupon.status}</Muted>
        </div>
        {coupon.status !== "STOPPED" ? (
          <Button variant="ghost" onClick={() => toggle.mutate()} disabled={toggle.isPending}>
            {coupon.status === "ACTIVE" ? t("promo.admin.pause") : t("promo.admin.resume")}
          </Button>
        ) : null}
      </div>
      <div className="mt-3 flex flex-wrap items-end gap-3">
        <Field label={t("promo.admin.userIds")} value={userIds} onChange={(e) => setUserIds(e.target.value)} />
        <Button variant="ghost" disabled={ids === null || issue.isPending} onClick={() => ids && issue.mutate(ids)}>
          {t("promo.admin.issue")}
        </Button>
      </div>
      {note ? <Muted>{note}</Muted> : null}
    </Panel>
  );
}
