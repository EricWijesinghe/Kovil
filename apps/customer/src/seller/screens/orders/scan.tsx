import { Button, Chip, Field, GlassCard, Screen, Txt, color } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { markSellerOrderShipped } from "../../../api/commerce";
import { undoSellerShipment } from "../../../api/sellerMobile";
import { USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { COURIER_CODES, isUndoOpen, isValidTrackingNumber, undoSecondsLeft, vibrateTick } from "../../tracking";
import { validateShipment } from "../../shipment";

const TICK_MS = 1000;
const CORNER = 18;

/** Tracking entry for one order: scan frame, courier chips, Save, then a 30-minute Undo toast. */
export default function ScanTrackingScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { orderId = "" } = useLocalSearchParams<{ orderId?: string }>();
  const [trackingNo, setTrackingNo] = useState("");
  const [carrierCode, setCarrierCode] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [shippedAt, setShippedAt] = useState<number | null>(null);
  const [now, setNow] = useState(() => Date.now());
  const [undone, setUndone] = useState(false);

  const undoOpen = shippedAt !== null && !undone && isUndoOpen(shippedAt, now);

  useEffect(() => {
    if (!undoOpen) return undefined;
    const timer = setInterval(() => setNow(Date.now()), TICK_MS);
    return () => clearInterval(timer);
  }, [undoOpen]);

  const save = async () => {
    const problems = validateShipment({ carrierCode, trackingNo });
    if (Object.keys(problems).length > 0 || !token) {
      setError(t("barcode.errorInvalid"));
      return;
    }
    setBusy(true);
    setError(null);
    try {
      if (!USE_MOCK) await markSellerOrderShipped(token, orderId, { carrierCode, trackingNo: trackingNo.trim() });
      vibrateTick();
      setUndone(false);
      setShippedAt(Date.now());
      setNow(Date.now());
    } catch {
      setError(t("barcode.errorSave"));
    } finally {
      setBusy(false);
    }
  };

  const undo = async () => {
    if (!token) return;
    setBusy(true);
    try {
      if (!USE_MOCK) await undoSellerShipment(token, orderId);
      setUndone(true);
    } catch {
      setError(t("barcode.errorUndo"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen>
      <Txt variant="title">{t("barcode.title")}</Txt>
      <View style={{ height: 120, alignItems: "center", justifyContent: "center" }}>
        <ScanFrame />
        <Txt dim>{t("barcode.cameraHint")}</Txt>
      </View>
      <Field
        label={t("barcode.trackingLabel")}
        value={trackingNo}
        autoCapitalize="characters"
        error={trackingNo.length > 0 && !isValidTrackingNumber(trackingNo) ? t("order.errorTracking") : undefined}
        onChangeText={setTrackingNo}
      />
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>
        {COURIER_CODES.map((code) => (
          <Chip key={code} label={code} selected={carrierCode === code} onPress={() => setCarrierCode(code)} />
        ))}
      </View>
      {error ? <Txt tone={color.danger}>{error}</Txt> : null}
      <Button label={t("barcode.save")} busy={busy} disabled={!token} onPress={() => void save()} />
      {undoOpen ? (
        <GlassCard>
          <Txt>{t("barcode.undoToast", { seconds: undoSecondsLeft(shippedAt ?? now, now) })}</Txt>
          <Button label={t("barcode.undo")} kind="glass" busy={busy} onPress={() => void undo()} />
        </GlassCard>
      ) : null}
    </Screen>
  );
}

/** Horizontal scan box drawn as four corner markers only. */
function ScanFrame() {
  const corner = { position: "absolute" as const, width: CORNER, height: CORNER, borderColor: color.saffron };
  return (
    <View style={{ width: 280, height: 96 }}>
      <View style={[corner, { top: 0, left: 0, borderTopWidth: 2, borderLeftWidth: 2 }]} />
      <View style={[corner, { top: 0, right: 0, borderTopWidth: 2, borderRightWidth: 2 }]} />
      <View style={[corner, { bottom: 0, left: 0, borderBottomWidth: 2, borderLeftWidth: 2 }]} />
      <View style={[corner, { bottom: 0, right: 0, borderBottomWidth: 2, borderRightWidth: 2 }]} />
    </View>
  );
}
