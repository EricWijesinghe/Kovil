import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { env } from "../api/instance";
import { createSellerCouponAdminApi, type SellerCouponReview as SellerCouponRow } from "../api/promo";
import { Button, Failed, Loading, Muted, Panel } from "../ui/primitives";
import { t } from "../i18n/useT";
import { isHighDiscount } from "./couponRules";

const sellerApi = createSellerCouponAdminApi(createApiClient(env, navigator.language));
const SELLER_KEY = ["promo", "seller-coupons"];
const RULE_KEY = ["promo", "duplicate-rule"];

/** In-progress seller coupons for review (A2-06). Rows above 70% get a red dot; Stop halts new issuance only. */
export function SellerCouponReview({ canManage }: { canManage: boolean }) {
  const list = useQuery({ queryKey: SELLER_KEY, queryFn: () => sellerApi.listInProgress() });
  return (
    <Panel>
      <p className="font-medium text-ink">{t("promo.review.title")}</p>
      <Muted>{t("promo.review.subtitle")}</Muted>
      {list.isPending ? <Loading label={t("cn.loading")} /> : null}
      {list.isError ? <Failed message={t("promo.review.loadFailed")} retryLabel={t("cn.retry")} onRetry={() => void list.refetch()} /> : null}
      {list.data?.length === 0 ? <Muted>{t("promo.review.empty")}</Muted> : null}
      {list.data?.map((c) => <SellerCouponItem key={c.id} coupon={c} canManage={canManage} />)}
    </Panel>
  );
}

function SellerCouponItem({ coupon, canManage }: { coupon: SellerCouponRow; canManage: boolean }) {
  const qc = useQueryClient();
  const [confirming, setConfirming] = useState(false);
  const stop = useMutation({
    mutationFn: () => sellerApi.stop(coupon.id),
    onSuccess: () => {
      setConfirming(false);
      void qc.invalidateQueries({ queryKey: SELLER_KEY });
    },
  });
  const high = isHighDiscount(coupon.kind, coupon.percent);
  const rate = coupon.kind === "PERCENT" ? t("promo.review.percentOff", { percent: coupon.percent ?? 0 }) : String(coupon.valueKrw ?? 0);
  return (
    <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
      <div className="flex items-center gap-2">
        {high ? <span role="img" aria-label={t("promo.review.highRate")} className="inline-block h-2 w-2 rounded-full bg-danger" /> : null}
        <div>
          <p className="text-ink">{coupon.name} · {coupon.sellerName}</p>
          <Muted>{rate} · {coupon.status}</Muted>
        </div>
      </div>
      {canManage ? (
        confirming ? (
          <div className="flex flex-col gap-1">
            <Muted>{t("promo.review.stopBody")}</Muted>
            <Button variant="ghost" onClick={() => stop.mutate()} disabled={stop.isPending}>{t("promo.review.confirmStop")}</Button>
          </div>
        ) : (
          <Button variant="ghost" onClick={() => setConfirming(true)}>{t("promo.review.stop")}</Button>
        )
      ) : null}
      {stop.isSuccess ? <Muted>{t("promo.review.stopped")}</Muted> : null}
    </div>
  );
}

/** One toggle: whether seller and Kovil coupons may be used together on an order. ADMIN only (A2-06). */
export function DuplicateRuleToggle({ canManage }: { canManage: boolean }) {
  const qc = useQueryClient();
  const rule = useQuery({ queryKey: RULE_KEY, queryFn: () => sellerApi.getDuplicateRule() });
  const save = useMutation({
    mutationFn: (allow: boolean) => sellerApi.setDuplicateRule(allow),
    onSuccess: () => void qc.invalidateQueries({ queryKey: RULE_KEY }),
  });
  const on = rule.data?.allowSellerWithKovil ?? false;
  return (
    <Panel>
      <p className="font-medium text-ink">{t("promo.duplicate.title")}</p>
      <div className="mt-3 flex items-center justify-between gap-3">
        <span className="text-ink">{t("promo.duplicate.label")}</span>
        <button
          type="button"
          role="switch"
          aria-checked={on}
          disabled={!canManage || !rule.isSuccess || save.isPending}
          onClick={() => save.mutate(!on)}
          className="glass min-h-11 min-w-16 rounded-full px-4 text-ink disabled:opacity-50"
        >
          {on ? t("promo.duplicate.on") : t("promo.duplicate.off")}
        </button>
      </div>
      {save.isSuccess ? <Muted>{t("promo.duplicate.saved")}</Muted> : null}
      {save.isError ? <Muted>{t("promo.duplicate.saveFailed")}</Muted> : null}
    </Panel>
  );
}
