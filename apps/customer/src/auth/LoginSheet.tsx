import { Button, GlassSheet, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";

/** Guest sign-in prompt (prototype c-login-sheet). Sign in opens the sign-in route; close dismisses in place. */
export function LoginSheet({ visible, onClose }: { visible: boolean; onClose: () => void }) {
  const { t } = useT();
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.sheet}>
        <Txt variant="title">{t("shop.signInPrompt")}</Txt>
        <Button
          label={t("shop.signIn")}
          onPress={() => {
            onClose();
            router.push("/(auth)/sign-in");
          }}
        />
        <Button label={t("shop.close")} kind="glass" onPress={onClose} />
      </View>
    </GlassSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { gap: space.md, padding: space.lg },
});
