import { Ionicons } from "@expo/vector-icons";
import { Txt, Screen, color, space } from "@kovil/ui";
import { Link, router, useLocalSearchParams } from "expo-router";
import { Pressable, StyleSheet, View } from "react-native";
import { AuthForm } from "../../src/auth/AuthForm";
import { authHref } from "../../src/auth/signInHref";
import { useT } from "../../src/i18n";

/** Prototype v1.3 login chrome: back, centred title, hairline under a 52px bar. */
export default function SignInScreen() {
  const { t } = useT();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  return (
    <Screen>
      <View style={styles.bar}>
        <Pressable onPress={() => router.back()} accessibilityRole="button" accessibilityLabel={t("shop.back")} style={styles.back}>
          <Ionicons name="chevron-back" size={24} color={color.text} />
        </Pressable>
        <Txt variant="bodyLg">{t("auth.signIn")}</Txt>
        <View style={styles.back} />
      </View>
      {returnTo ? <Txt variant="bodyLg">{t("auth.gate.offer")}</Txt> : null}
      <AuthForm intent="in" returnTo={returnTo} />
      <Link href={authHref("sign-up", returnTo)} accessibilityRole="link">
        <Txt dim>{t("auth.noAccount")}</Txt>
      </Link>
    </Screen>
  );
}

const styles = StyleSheet.create({
  bar: {
    flexDirection: "row",
    alignItems: "center",
    justifyContent: "space-between",
    minHeight: 52,
    paddingHorizontal: space.sm,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: color.line,
  },
  back: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
});
