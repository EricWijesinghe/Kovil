import { Button, Txt, color, formatKrw } from "@kovil/ui";
import { useState } from "react";
import { type PickupInfoView, getReturnPickupInfo } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";

type CopyState = "idle" | "copied" | "failed";

/** One tap copies the buyer's return pickup block, then shows the return shipping the refund deducts. */
export function ReturnPickupCopy({ id }: { id: string }) {
  const { t } = useT();
  const { token } = useSession();
  const [busy, setBusy] = useState(false);
  const [info, setInfo] = useState<PickupInfoView | null>(null);
  const [state, setState] = useState<CopyState>("idle");

  const copy = async () => {
    if (!token) return;
    setBusy(true);
    setState("idle");
    try {
      const next = await getReturnPickupInfo(token, id);
      setInfo(next);
      const clipboard = globalThis.navigator?.clipboard;
      if (!clipboard) throw new Error("clipboard unavailable");
      await clipboard.writeText(next.copyText);
      setState("copied");
    } catch {
      setState("failed");
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <Button label={t("sellerOps.pickup.copy")} busy={busy} onPress={() => void copy()} />
      {info ? (
        <Txt variant="caption">
          {t("sellerOps.pickup.deduction", { amount: formatKrw(info.returnShippingDeductionKrw) })}
        </Txt>
      ) : null}
      {state === "copied" ? <Txt variant="caption" accessibilityRole="text">{t("sellerOps.pickup.copied")}</Txt> : null}
      {state === "failed" ? (
        <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.pickup.copyFailed")}</Txt>
      ) : null}
    </>
  );
}
