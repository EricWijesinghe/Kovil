import { Button } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../i18n";

/** Order-detail entry point into the return/exchange request screen. Eligibility is checked there. */
export function ReturnEntryButton({ orderId }: { orderId: string }) {
  const { t } = useT();
  return (
    <Button
      label={t("returns.start")}
      kind="glass"
      onPress={() => router.push({ pathname: "/(shop)/returns/new", params: { orderId } })}
    />
  );
}
