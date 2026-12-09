import { Button, Txt, color } from "@kovil/ui";
import { receiveReturn } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { useSellerAction } from "./useSellerAction";

/** "Confirm return": the returned goods arrived. Starts the 3-business-day auto-refund clock. */
export function ReturnReceive({ id, onChanged }: { id: string; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);

  return (
    <>
      <Txt variant="caption">{t("sellerOps.returns.autoRefundHint")}</Txt>
      <Button label={t("sellerOps.returns.confirm")} busy={busy} onPress={() => token && void run(() => receiveReturn(token, id))} />
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </>
  );
}
