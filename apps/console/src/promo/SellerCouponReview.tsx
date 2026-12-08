import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { type CouponView } from "../api/promo";
import { errorMessage } from "../api/errors";
import { t } from "../i18n/useT";
import { Badge, Button, Failed, Loading, Muted, Panel } from "../ui/primitives";
import { canStopCoupon } from "./couponRules";
import { PROMO_QUERY_KEY, promoApi } from "./promoClient";
import { StackingRuleToggle } from "./StackingRuleToggle";

const REVIEW_KEY = [...PROMO_QUERY_KEY, "seller-review"];

/** Seller coupon review queue: seller-funded coupons, the 70% share highlight, and the stop action. */
export function SellerCouponReview() {
  const review = useQuery({ queryKey: REVIEW_KEY, queryFn: () => promoApi.sellerReview() });
  return (
    <div className="flex flex-col gap-4">
      {review.isPending ? <Loading label={t("cn.loading")} /> : null}
      {review.isError ? (
        <Failed message={errorMessage(review.error)} retryLabel={t("cn.retry")} onRetry={() => void review.refetch()} />
      ) : null}
      {review.data ? (
        <Panel>
          {review.data.highlight ? <Badge label={t("promo.review.alert", { threshold: review.data.thresholdPct })} tone="urgency" /> : null}
          <Muted>
            {t("promo.review.share", {
              seller: review.data.activeSellerCount,
              active: review.data.activeCount,
              share: review.data.sellerSharePct,
            })}
          </Muted>
        </Panel>
      ) : null}
      {review.data?.coupons.length === 0 ? <Muted>{t("promo.review.empty")}</Muted> : null}
      {review.data?.coupons.map((c) => <SellerCouponRow key={c.id} coupon={c} />)}
      <StackingRuleToggle />
    </div>
  );
}

function SellerCouponRow({ coupon }: { coupon: CouponView }) {
  const qc = useQueryClient();
  const stop = useMutation({
    mutationFn: () => promoApi.stop(coupon.id),
    onSuccess: () => void qc.invalidateQueries({ queryKey: PROMO_QUERY_KEY }),
  });
  const confirmStop = () => {
    if (window.confirm(t("promo.review.stopConfirm", { name: coupon.name }))) stop.mutate();
  };
  return (
    <Panel>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="font-medium text-ink">{coupon.name} · {t("promo.review.seller", { id: coupon.sellerUserId ?? "-" })}</p>
          <Muted>
            {t("promo.admin.redeemed", { used: coupon.redeemedCount, quota: coupon.totalQuota ?? "∞" })} · {coupon.status}
          </Muted>
        </div>
        {canStopCoupon(coupon) ? (
          <Button variant="danger" onClick={confirmStop} disabled={stop.isPending}>
            {t("promo.review.stop")}
          </Button>
        ) : (
          <Badge label={t("promo.review.stopped")} />
        )}
      </div>
      {stop.isError ? <Muted>{errorMessage(stop.error)}</Muted> : null}
    </Panel>
  );
}
