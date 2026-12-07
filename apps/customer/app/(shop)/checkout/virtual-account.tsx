import { Button, Glass, Screen, Txt, formatKrw, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { View } from "react-native";
import { useT } from "../../../src/i18n";

/** Shown after a virtual-account checkout. Deposit is confirmed by the server webhook, not by this screen. */
export default function VirtualAccountScreen() {
  const { t } = useT();
  const params = useLocalSearchParams<{
    orderId?: string;
    amount?: string;
    bankCode?: string;
    accountNumber?: string;
    dueAt?: string;
  }>();
  const due = params.dueAt ? new Date(params.dueAt) : null;
  const dueText = due && !Number.isNaN(due.getTime()) ? due.toLocaleString() : "-";
  const amount = Number(params.amount ?? 0);

  return (
    <Screen>
      <Txt variant="title">{t("payment.va.title")}</Txt>
      <Txt dim>{t("payment.va.hint")}</Txt>
      <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }} accessibilityRole="summary">
        <Row label={t("payment.va.bank")} value={params.bankCode ?? "-"} />
        <Row label={t("payment.va.account")} value={params.accountNumber ?? "-"} />
        <Row label={t("payment.va.amount")} value={formatKrw(amount)} />
        <Row label={t("payment.va.due")} value={dueText} />
      </Glass>
      <Txt dim accessibilityRole="alert">{t("payment.va.expiryNote")}</Txt>
      <Button
        label={t("payment.va.viewOrder")}
        kind="glass"
        onPress={() => router.replace({ pathname: "/(shop)/orders/[id]", params: { id: params.orderId ?? "" } })}
      />
    </Screen>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <View style={{ flexDirection: "row", justifyContent: "space-between", gap: space.sm }}>
      <Txt dim>{label}</Txt>
      <Txt accessibilityLabel={`${label} ${value}`}>{value}</Txt>
    </View>
  );
}
