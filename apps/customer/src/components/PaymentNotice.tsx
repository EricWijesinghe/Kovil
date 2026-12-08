import { Glass, Txt, radius, space } from "@kovil/ui";
import { useT } from "../i18n";
import type { PayNotice } from "../payment/methods";

const LINE_KEYS: Record<PayNotice, string[]> = {
  OVERSEAS_KRW: ["payment.notice.krwCharge", "payment.notice.krwRefund"],
  KOREAN_ID: ["payment.notice.koreanId"],
  BANK: ["payment.notice.bank"],
};

/** Shown under the picker before payment. Overseas cards get the KRW charge and refund box; others one line. */
export function PaymentNotice({ kind }: { kind: PayNotice }) {
  const { t } = useT();
  return (
    <Glass radius={radius.lg} style={{ padding: space.sm, gap: 4 }}>
      {LINE_KEYS[kind].map((key) => (
        <Txt key={key} variant="caption" dim>{t(key)}</Txt>
      ))}
    </Glass>
  );
}
