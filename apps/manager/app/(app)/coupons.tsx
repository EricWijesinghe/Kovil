import { Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import type { CouponView } from "../../src/api/content";
import { canStopCoupons } from "../../src/auth/policy";
import { useMe } from "../../src/auth/SessionProvider";
import { useAction } from "../../src/hooks";
import { useT } from "../../src/i18n";
import { groupDigits } from "../../src/i18n/translate";
import { qk } from "../../src/queryKeys";
import { kstStamp } from "../../src/rules/time";
import { contentApi } from "../../src/services";
import { ConfirmSheet } from "../../src/ui/ConfirmSheet";
import { SectionScreen } from "../../src/ui/Gate";
import { AButton, Panel, Status } from "../../src/ui/Kit";
import { Empty, QueryView } from "../../src/ui/States";

/** a-coupons (A-11) status view. Creating coupons stays on the PC console; Stop halts new issuing (ADMIN). */
export default function Coupons() {
  const { t } = useT();
  const q = useQuery({ queryKey: qk.coupons, queryFn: contentApi.coupons });
  return (
    <SectionScreen
      section="coupons"
      title={t("sec.coupons")}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      <Txt variant="caption" dim>
        {t("coupon.createWeb")}
      </Txt>
      <QueryView q={q}>
        {(rows) =>
          rows.length === 0 ? (
            <Empty />
          ) : (
            <>
              {rows.map((c) => (
                <Coupon key={c.id} c={c} />
              ))}
            </>
          )
        }
      </QueryView>
    </SectionScreen>
  );
}

function Coupon({ c }: { c: CouponView }) {
  const { t, code } = useT();
  const me = useMe();
  const [confirm, setConfirm] = useState(false);
  const stop = useAction(() => contentApi.stopCoupon(c.id), [qk.coupons]);
  const value =
    c.kind === "PERCENT"
      ? `${c.percent ?? 0}%${c.capKrw ? ` · ${t("coupon.cap", { amount: groupDigits(c.capKrw) })}` : ""}`
      : t("c.krw", { amount: groupDigits(c.valueKrw ?? 0) });
  return (
    <Panel>
      <Status label={code("coupon.status.", c.status)} tone={c.status === "ACTIVE" ? "green" : "gray"} />
      <Txt variant="title">{c.name}</Txt>
      <Txt>{value}</Txt>
      <Txt
        variant="caption"
        dim
      >{`${code("coupon.funding.", c.funding)} · ${kstStamp(c.startsAt)} ~ ${kstStamp(c.endsAt)}`}</Txt>
      <Txt variant="caption" dim>
        {`${t("coupon.redeemed", { used: groupDigits(c.redeemedCount) })} · ${c.totalQuota === null ? t("coupon.unlimited") : t("coupon.quota", { n: groupDigits(c.totalQuota) })}`}
      </Txt>
      {c.status !== "STOPPED" && canStopCoupons(me.role) ? (
        <AButton kind="redO" small label={t("coupon.stop")} onPress={() => setConfirm(true)} />
      ) : null}
      <ConfirmSheet
        visible={confirm}
        danger
        title={t("coupon.stopTitle")}
        confirmLabel={t("coupon.stop")}
        textOptional
        warn={t("coupon.stopWarn")}
        onClose={() => setConfirm(false)}
        onConfirm={() => stop.mutateAsync([])}
      />
    </Panel>
  );
}
