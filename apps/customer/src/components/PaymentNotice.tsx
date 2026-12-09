import { Glass, Press, Txt, radius, space } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../i18n";
import type { PayNotice } from "../payment/methods";

const LINE_KEYS: Record<PayNotice, string[]> = {
  OVERSEAS_KRW: ["payment.notice.krwCharge", "payment.notice.krwRefund"],
  KOREAN_ID: ["payment.notice.koreanId"],
  BANK: ["payment.notice.bank"],
};

const REFUND_KEYS = ["payment.notice.refundStep1", "payment.notice.refundStep2", "payment.notice.refundStep3", "payment.notice.receipt"];

/** Shown under the picker before payment. Overseas cards add a collapsed refund timing box (C-41, C-51). */
export function PaymentNotice({ kind }: { kind: PayNotice }) {
  const { t } = useT();
  const [refundOpen, setRefundOpen] = useState(false);
  return (
    <Glass radius={radius.lg} style={{ padding: space.sm, gap: 4 }}>
      {LINE_KEYS[kind].map((key) => (
        <Txt key={key} variant="caption" dim>{t(key)}</Txt>
      ))}
      {kind === "OVERSEAS_KRW" ? (
        <>
          <Press onPress={() => setRefundOpen(!refundOpen)} accessibilityRole="button" accessibilityState={{ expanded: refundOpen }}>
            <Txt variant="caption" dim>{`${refundOpen ? "▾" : "▸"} ${t("payment.notice.refundTitle")}`}</Txt>
          </Press>
          {refundOpen ? REFUND_KEYS.map((key) => (
            <Txt key={key} variant="caption" dim>{t(key)}</Txt>
          )) : null}
        </>
      ) : null}
    </Glass>
  );
}
