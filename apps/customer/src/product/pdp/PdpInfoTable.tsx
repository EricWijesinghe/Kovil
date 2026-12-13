import { Press, Txt, color, formatKrw, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { EARN_OOTD_POINTS } from "./pdpConstants";
import { reviewPointsAt, shipsBy } from "./pdpModel";

/** Info table under the price (c-product kv rows): Size, Payment (cards OK, MD-4), Shipping with ships-by date, Points. */
export function PdpInfoTable({ sizeValue, onSizeGuide, priceKrw, shippingKrw, dispatchDays, locale }: {
  sizeValue: string | null; onSizeGuide: (() => void) | null; priceKrw: number; shippingKrw: number; dispatchDays: number; locale: string;
}) {
  const { t } = useT();
  const by = shipsBy(new Date(), dispatchDays).toLocaleDateString(locale, { month: "short", day: "numeric" });
  const ship = shippingKrw === 0 ? t("pdpx.info.shipFree") : formatKrw(shippingKrw);
  return (
    <View style={styles.table}>
      {sizeValue !== null ? (
        <Row label={t("pdpx.info.size")}>
          <Txt variant="body">{sizeValue}</Txt>
          {onSizeGuide ? (
            <Press onPress={onSizeGuide} accessibilityRole="link">
              <Txt variant="body" style={styles.link}>{t("pdpx.info.sizeGuide")}</Txt>
            </Press>
          ) : null}
        </Row>
      ) : null}
      <Row label={t("pdpx.info.payment")}><Txt variant="body">{t("pdpx.info.paymentValue")}</Txt></Row>
      <Row label={t("pdpx.info.shipping")}><Txt variant="body">{t("pdpx.info.shippingValue", { fee: ship, days: dispatchDays, date: by })}</Txt></Row>
      <Row label={t("pdpx.info.points")}>
        <Txt variant="body">{t("pdpx.info.pointsValue", { review: reviewPointsAt(priceKrw).toLocaleString("en-US"), ootd: EARN_OOTD_POINTS.toLocaleString("en-US") })}</Txt>
      </Row>
    </View>
  );
}

function Row({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <View style={styles.row}>
      <Txt variant="body" dim style={styles.label}>{label}</Txt>
      <View style={styles.value}>{children}</View>
    </View>
  );
}

const styles = StyleSheet.create({
  table: { paddingHorizontal: space.lg, paddingVertical: space.sm, borderTopWidth: 1, borderBottomWidth: 1, borderColor: color.line, gap: space.sm },
  row: { flexDirection: "row", gap: space.md },
  label: { width: 76 },
  value: { flex: 1, flexDirection: "row", flexWrap: "wrap", gap: space.xs },
  link: { textDecorationLine: "underline" },
});
