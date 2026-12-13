import { Icon, Txt, color, type IconName } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { Pressable, View } from "react-native";
import { useT } from "../i18n";
import type { CheckoutMethodOption } from "../api/paymentMethods";
import { mvpMethods, orderMethods, pgFeePercent, type PayMethodCode } from "../payment/methods";

const LABEL_KEY: Record<PayMethodCode, string> = {
  KOREAN_CARD: "payment.method.koreanCard",
  OVERSEAS_CARD: "payment.method.overseasCard",
  BANK_TRANSFER: "payment.method.bankTransfer",
  KAKAO_PAY: "payment.method.kakaoPay",
  NAVER_PAY: "payment.method.naverPay",
  TOSS_PAY: "payment.method.tossPay",
  PAYPAL: "payment.method.paypal",
};

/** Methods drawn with the 1.8 px line-icon set. Others keep their Ionicons glyph until the set has a card/bank path. */
const LINE_ICON: Partial<Record<PayMethodCode, IconName>> = {
  OVERSEAS_CARD: "globe",
  KAKAO_PAY: "wallet",
  NAVER_PAY: "wallet",
  TOSS_PAY: "wallet",
  PAYPAL: "wallet",
};

const ICON: Partial<Record<PayMethodCode, keyof typeof Ionicons.glyphMap>> = {
  KOREAN_CARD: "card-outline",
  BANK_TRANSFER: "business-outline",
};

/** Radio list of enabled MVP checkout methods, each with its PG fee. Server decides what is enabled; phase-2 methods never show. */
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
      {orderMethods(mvpMethods(methods)).map((m) => {
        const selected = value === m.method;
        const lineIcon = LINE_ICON[m.method];
        const ionIcon = ICON[m.method];
        return (
          <Pressable
            key={m.method}
            accessibilityRole="radio"
            accessibilityState={{ checked: selected }}
            onPress={() => onChange(m.method)}
            style={{ flexDirection: "row", alignItems: "center", gap: 10, paddingVertical: 10 }}
          >
            <Ionicons name={selected ? "radio-button-on" : "radio-button-off"} size={20} color={selected ? color.brand.onBg : color.text} />
            {lineIcon ? <Icon name={lineIcon} size={18} color={color.text} /> : ionIcon ? <Ionicons name={ionIcon} size={18} color={color.text} /> : null}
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
