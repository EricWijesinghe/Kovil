import { Glass, Press, Txt, radius, space } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../i18n";
import { overseasNoticeKeys, type PayNotice } from "../payment/methods";

const LINE_KEYS: Record<Exclude<PayNotice, "OVERSEAS_KRW">, string[]> = {
  KOREAN_ID: ["payment.notice.koreanId"],
  BANK: ["payment.notice.bank"],
};

/** Shown under the picker before payment. Overseas cards get the expandable KRW charge and refund box; others one line. */
export function PaymentNotice({ kind }: { kind: PayNotice }) {
  const { t } = useT();
  const [open, setOpen] = useState(false);
  if (kind !== "OVERSEAS_KRW") {
    return (
      <Glass radius={radius.lg} style={{ padding: space.sm, gap: 4 }}>
        {LINE_KEYS[kind].map((key) => (
          <Txt key={key} variant="caption" dim>{t(key)}</Txt>
        ))}
      </Glass>
    );
  }
  return (
    <Press onPress={() => setOpen((v) => !v)} accessibilityRole="button" accessibilityState={{ expanded: open }}>
      <Glass radius={radius.lg} style={{ padding: space.sm, gap: 4 }}>
        {overseasNoticeKeys(open).map((key) => (
          <Txt key={key} variant="caption" dim>{t(key)}</Txt>
        ))}
        <Txt variant="caption">{t(open ? "payment.notice.less" : "payment.notice.more")}</Txt>
      </Glass>
    </Press>
  );
}
