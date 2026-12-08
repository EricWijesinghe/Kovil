import { Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { Pressable, View } from "react-native";
import { useT } from "../i18n";
import type { CheckoutMethodOption } from "../api/paymentMethods";
import { orderMethods, pgFeePercent, type PayMethodCode } from "../payment/methods";

const LABEL_KEY: Record<PayMethodCode, string> = {
  KOREAN_CARD: "payment.method.koreanCard",
  OVERSEAS_CARD: "payment.method.overseasCard",
  BANK_TRANSFER: "payment.method.bankTransfer",
  KAKAO_PAY: "payment.method.kakaoPay",
  NAVER_PAY: "payment.method.naverPay",
  TOSS_PAY: "payment.method.tossPay",
  PAYPAL: "payment.method.paypal",
};

const ICON: Record<PayMethodCode, keyof typeof Ionicons.glyphMap> = {
  KOREAN_CARD: "card-outline",
  OVERSEAS_CARD: "globe-outline",
  BANK_TRANSFER: "business-outline",
  KAKAO_PAY: "wallet-outline",
  NAVER_PAY: "wallet-outline",
  TOSS_PAY: "wallet-outline",
  PAYPAL: "wallet-outline",
};

/** Radio list of enabled checkout methods, each with its PG fee. Server decides what is enabled. */
export function PaymentMethodPicker({
  methods,
  value,
  lastUsed,
  onChange,
}: {
  methods: CheckoutMethodOption[];
  value: PayMethodCode | null;
  lastUsed: PayMethodCode | null;
  onChange: (m: PayMethodCode) => void;
}) {
  const { t } = useT();
  return (
    <View style={{ gap: 8 }} accessibilityRole="radiogroup">
      <View style={{ flexDirection: "row", alignItems: "center", gap: 6 }}>
        <Ionicons name="shield-checkmark" size={16} color={color.trust.text} />
        <Txt variant="bodyLg">{t("payment.methodTitle")}</Txt>
      </View>
      {orderMethods(methods).map((m) => {
        const selected = value === m.method;
        return (
          <Pressable
            key={m.method}
            accessibilityRole="radio"
            accessibilityState={{ checked: selected }}
            onPress={() => onChange(m.method)}
            style={{ flexDirection: "row", alignItems: "center", gap: 10, paddingVertical: 10 }}
          >
            <Ionicons name={selected ? "radio-button-on" : "radio-button-off"} size={20} color={selected ? color.brand.onBg : color.text} />
            <Ionicons name={ICON[m.method]} size={18} color={color.text} />
            <Txt variant="body" style={{ flex: 1 }}>{t(LABEL_KEY[m.method])}</Txt>
            {m.pgFeeBp !== null ? <Txt dim variant="caption">{t("payment.pgFee", { percent: pgFeePercent(m.pgFeeBp) })}</Txt> : null}
            {lastUsed === m.method ? <Txt dim variant="caption">{t("payment.lastUsed")}</Txt> : null}
          </Pressable>
        );
      })}
      <Txt dim variant="caption">{t("payment.refundSameMethod")}</Txt>
    </View>
  );
}
