import { Button, GlassCard, Press, Txt, space } from "@kovil/ui";
import { router, type Href } from "expo-router";
import { Modal, StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { signInHref, signUpHref } from "./loginGate";

/** Bottom login sheet body. Loaded on first open so the eager bundle stays within budget. */
export default function LoginSheetView({ target, onClose }: { target: string | null; onClose: () => void }) {
  const { t } = useT();
  if (target === null) return null;
  const go = (href: Href) => {
    onClose();
    router.push(href);
  };
  return (
    <Modal transparent animationType="slide" visible onRequestClose={onClose}>
      <Press onPress={onClose} accessibilityLabel={t("shop.close")} style={StyleSheet.absoluteFill}>
        <View style={StyleSheet.absoluteFill} />
      </Press>
      <View style={styles.sheet} pointerEvents="box-none">
        <GlassCard strong style={styles.card}>
          <Txt variant="title">{t("loginSheet.title")}</Txt>
          <Txt dim>{t("loginSheet.body")}</Txt>
          <Button label={t("auth.signIn")} onPress={() => go(signInHref(target))} />
          <Button label={t("auth.signUp")} kind="glass" onPress={() => go(signUpHref(target))} />
          <Press onPress={onClose} accessibilityRole="button" style={styles.later}>
            <Txt variant="caption" dim>{t("shop.close")}</Txt>
          </Press>
        </GlassCard>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  sheet: { position: "absolute", start: 0, end: 0, bottom: 0 },
  card: { padding: space.xl, gap: space.md, borderBottomStartRadius: 0, borderBottomEndRadius: 0 },
  later: { alignItems: "center", paddingVertical: space.sm },
});
