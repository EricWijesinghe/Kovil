import { Button, GlassSheet, Txt } from "@kovil/ui";
import { useT } from "../../i18n";
import { stopModalCopy } from "./logic";

/** Confirmation before stopping a coupon. Copy says only new issuance stops (S2-11). */
export function StopCouponSheet({
  visible,
  busy,
  onCancel,
  onConfirm,
}: {
  visible: boolean;
  busy: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const { t } = useT();
  const copy = stopModalCopy();
  return (
    <GlassSheet visible={visible} onClose={onCancel}>
      <Txt variant="bodyLg">{t(copy.titleKey)}</Txt>
      <Txt variant="caption" dim>{t(copy.bodyKey)}</Txt>
      <Button label={t(copy.confirmKey)} kind="primary" busy={busy} disabled={busy} onPress={onConfirm} />
      <Button label={t(copy.cancelKey)} kind="glass" disabled={busy} onPress={onCancel} />
    </GlassSheet>
  );
}
