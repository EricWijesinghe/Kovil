import { Button } from "@kovil/ui";
import { Linking } from "react-native";
import { useEffect, useState } from "react";
import { useT } from "../i18n";
import { listMyReceipts, statementUrl, type PaymentReceipt } from "./api";

interface Link {
  key: string;
  label: string;
  url: string;
}

/** Card slip and cash receipt links per payment, plus the 거래명세서 HTML page. */
export function ReceiptLinks({ token, orderId }: { token: string | undefined; orderId: string }) {
  const { t } = useT();
  const [receipts, setReceipts] = useState<PaymentReceipt[]>([]);

  useEffect(() => {
    if (!token) return;
    listMyReceipts(token, orderId)
      .then(setReceipts)
      .catch(() => setReceipts([]));
  }, [token, orderId]);

  const links = receipts.flatMap((r): Link[] => [
    ...(r.cardReceiptUrl ? [{ key: `${r.paymentId}-card`, label: t("purchase.cardSlip"), url: r.cardReceiptUrl }] : []),
    ...(r.cashReceiptUrl ? [{ key: `${r.paymentId}-cash`, label: t("purchase.cashReceipt"), url: r.cashReceiptUrl }] : []),
  ]);

  return (
    <>
      {links.map((l) => (
        <Button key={l.key} label={l.label} kind="glass" onPress={() => void Linking.openURL(l.url)} />
      ))}
      <Button label={t("purchase.statement")} kind="glass" onPress={() => void Linking.openURL(statementUrl(orderId))} />
    </>
  );
}
