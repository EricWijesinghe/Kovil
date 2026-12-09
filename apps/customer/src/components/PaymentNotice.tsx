import { Glass, Txt, radius, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { Pressable, View } from "react-native";
import { useState } from "react";
import { useT } from "../i18n";
import type { PayNotice } from "../payment/methods";

const LINE_KEYS: Record<PayNotice, string[]> = {
  OVERSEAS_KRW: ["payment.notice.krwCharge", "payment.notice.krwRefund", "payment.notice.threeDs"],
  KOREAN_ID: ["payment.notice.koreanId"],
  BANK: ["payment.notice.bank"],
};

/** Shown under the picker before payment. Overseas cards get the expandable KRW charge and refund box (C-41, first-stage notice); others one line. */
export function PaymentNotice({ kind }: { kind: PayNotice }) {
  const { t } = useT();
  const [open, setOpen] = useState(true);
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
    <Glass radius={radius.lg} style={{ padding: space.sm, gap: 4 }}>
      <Pressable accessibilityRole="button" accessibilityState={{ expanded: open }} onPress={() => setOpen((v) => !v)} style={{ flexDirection: "row", alignItems: "center", gap: 6 }}>
        <Txt variant="bodyLg" style={{ flex: 1 }}>{t("payment.notice.overseasTitle")}</Txt>
        <Ionicons name={open ? "chevron-up" : "chevron-down"} size={16} />
      </Pressable>
      {open ? (
        <View style={{ gap: 4 }}>
          {LINE_KEYS.OVERSEAS_KRW.map((key) => (
            <Txt key={key} variant="caption" dim>{t(key)}</Txt>
          ))}
        </View>
      ) : null}
    </Glass>
  );
}
