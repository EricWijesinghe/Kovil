import { Ionicons } from "@expo/vector-icons";
import { Button, Press, Screen, Txt, color, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../../src/i18n";

/** c-review-done: points earned for the review, then a prompt to post an OOTD with the same item. */
export default function ReviewDoneScreen() {
  const { t } = useT();
  const { productId = "", points = "0", photo = "0" } = useLocalSearchParams<{ productId: string; points: string; photo: string }>();
  const earned = Number.parseInt(points, 10);
  const hasPoints = Number.isFinite(earned) && earned > 0;

  return (
    <Screen>
      <View style={styles.body}>
        <Ionicons name="checkmark-circle" size={52} color={color.success} />
        <Txt variant="headline" style={styles.center} accessibilityRole="header">
          {hasPoints ? t("reviewDone.title", { points: earned.toLocaleString("en-US") }) : t("reviewDone.titlePlain")}
        </Txt>
        <Txt variant="body" dim style={styles.center}>{photo === "1" ? t("reviewDone.thanksPhoto") : t("reviewDone.thanks")}</Txt>
        <Press accessibilityRole="button" style={styles.card}
          onPress={() => router.push({ pathname: "/(shop)/community/write", params: productId ? { productId } : {} })}>
          <Ionicons name="camera-outline" size={22} color={color.text} />
          <View style={{ flex: 1 }}>
            <Txt variant="bodyLg">{t("reviewDone.ootdTitle")}</Txt>
            <Txt variant="caption" dim>{t("reviewDone.ootdSub")}</Txt>
          </View>
          <Ionicons name="chevron-forward" size={18} color={color.textDim} />
        </Press>
      </View>
      <Button label={t("reviewDone.done")} onPress={() => router.replace("/(shop)/orders")} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  body: { alignItems: "center", gap: space.md, paddingTop: 72, paddingBottom: space.xl },
  center: { textAlign: "center" },
  card: { flexDirection: "row", alignItems: "center", gap: space.md, alignSelf: "stretch", padding: space.md, borderRadius: radius.md, borderWidth: 1, borderColor: color.line, marginTop: space.md },
});
