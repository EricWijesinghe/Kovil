import { Button, Chip, Field, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { shipReturnExchange } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { EXCHANGE_CARRIERS, exchangeErrorKey, validateExchangeShipment, type ExchangeShipmentDraft } from "./exchangeShipment";

type Errors = Partial<Record<keyof ExchangeShipmentDraft, string>>;

/** S-29 "교환품 보내기": carrier pick list and tracking number for the replacement of a passed exchange. */
export function ExchangeShipmentForm({ id, onChanged }: { id: string; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [carrierCode, setCarrierCode] = useState("");
  const [trackingNo, setTrackingNo] = useState("");
  const [errors, setErrors] = useState<Errors>({});
  const [busy, setBusy] = useState(false);
  const [failure, setFailure] = useState<string | null>(null);

  const submit = async () => {
    const problems = validateExchangeShipment({ carrierCode, trackingNo });
    setErrors(problems);
    if (Object.keys(problems).length > 0 || !token) return;
    setBusy(true);
    setFailure(null);
    try {
      await shipReturnExchange(token, id, { carrierCode, trackingNo: trackingNo.trim() });
      onChanged();
    } catch (error) {
      setFailure(exchangeErrorKey(error));
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <Txt variant="caption" accessibilityRole="header">{t("sellerExchange.title")}</Txt>
      <Txt variant="caption">{t("sellerExchange.notice")}</Txt>
      <Txt variant="caption">{t("sellerExchange.carrier")}</Txt>
      <View accessibilityRole="radiogroup" accessibilityLabel={t("sellerExchange.carrier")} style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {EXCHANGE_CARRIERS.map((code) => (
          <Chip key={code} label={t(`sellerCenter.claim.carrier.${code}`)} selected={carrierCode === code} onPress={() => setCarrierCode(code)} />
        ))}
      </View>
      {errors.carrierCode ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t(errors.carrierCode)}</Txt> : null}
      <Field label={t("sellerExchange.tracking")} value={trackingNo} maxLength={40} keyboardType="ascii-capable"
        error={errors.trackingNo ? t(errors.trackingNo) : undefined} onChangeText={setTrackingNo} />
      <Button label={t("sellerExchange.submit")} busy={busy} onPress={() => void submit()} />
      {failure ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t(failure)}</Txt> : null}
    </>
  );
}
