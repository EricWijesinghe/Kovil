import { useEffect, useRef, useState } from "react";
import { Animated, Image, Linking, Modal, Pressable, StyleSheet, Text, View } from "react-native";
import { Glass, color, radius, space } from "@kovil/ui";
import { useT } from "../i18n";
import { recordLaunchEvent } from "./launchAdApi";
import { dayKey, secondsRemaining, type LaunchResponse } from "./launchAdLogic";
import { launchIdentity, writeHiddenKey } from "./launchAdStore";

const ENTER_MS = 320;
const TICK_MS = 250;

/** Full-screen creative. Skip enables after the countdown; close and skip both record an event. */
export function LaunchAdModal({ ad, onDone }: { ad: LaunchResponse; onDone: () => void }) {
  const { t } = useT();
  const [shownAt] = useState(() => Date.now());
  const [now, setNow] = useState(shownAt);
  const [hideToday, setHideToday] = useState(false);
  const enter = useRef(new Animated.Value(0)).current;
  const { deviceId } = launchIdentity(new Date());
  const left = secondsRemaining(shownAt, now, ad.countdownSeconds);

  useEffect(() => {
    recordLaunchEvent(ad.adId, deviceId, "IMPRESSION");
    Animated.timing(enter, { toValue: 1, duration: ENTER_MS, useNativeDriver: true }).start();
    const timer = setInterval(() => setNow(Date.now()), TICK_MS);
    return () => clearInterval(timer);
  }, [ad.adId, deviceId, enter]);

  const finish = (kind: "SKIP" | "CLOSE") => {
    recordLaunchEvent(ad.adId, deviceId, kind);
    if (hideToday) writeHiddenKey(dayKey(new Date()));
    onDone();
  };

  const tapCta = () => {
    if (!ad.ctaDeepLink) return;
    recordLaunchEvent(ad.adId, deviceId, "CLICK");
    void Linking.openURL(ad.ctaDeepLink).catch(() => undefined);
    finish("CLOSE");
  };

  const style = {
    opacity: enter,
    transform: [{ scale: enter.interpolate({ inputRange: [0, 1], outputRange: [0.94, 1] }) }],
  };

  return (
    <Modal transparent animationType="none" statusBarTranslucent onRequestClose={() => finish("CLOSE")}>
      <Animated.View style={[styles.scrim, style]}>
        <Glass radius={radius.lg} strong style={styles.card}>
          <Pressable accessibilityRole="button" onPress={tapCta} style={styles.media}>
            <Image source={{ uri: ad.mediaUrl }} style={styles.image} resizeMode="cover" accessibilityLabel={t("launchAd.label")} />
          </Pressable>
          <Text style={styles.badge}>{t("launchAd.label")}</Text>
          <Pressable
            accessibilityRole="button"
            accessibilityState={{ checked: hideToday }}
            onPress={() => setHideToday((v) => !v)}
            style={styles.toggle}
          >
            <Text style={styles.toggleText}>{hideToday ? "☑" : "☐"} {t("launchAd.hideToday")}</Text>
          </Pressable>
        </Glass>
        <Pressable
          accessibilityRole="button"
          accessibilityLabel={left > 0 ? t("launchAd.skipIn", { seconds: left }) : t("launchAd.skip")}
          disabled={left > 0}
          onPress={() => finish("SKIP")}
          style={styles.skip}
        >
          <Text style={styles.skipText}>{left > 0 ? left : t("launchAd.skip")}</Text>
        </Pressable>
      </Animated.View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  scrim: { flex: 1, backgroundColor: "rgba(12, 40, 92, 0.55)", justifyContent: "center", padding: space.lg },
  card: { overflow: "hidden", padding: space.md, gap: space.sm },
  media: { borderRadius: radius.md, overflow: "hidden" },
  image: { width: "100%", aspectRatio: 3 / 4 },
  badge: { color: color.textDim, fontSize: 12, alignSelf: "flex-end" },
  toggle: { paddingVertical: space.sm },
  toggleText: { color: color.text, fontSize: 15 },
  skip: {
    position: "absolute",
    top: space.xl,
    right: space.lg,
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: "center",
    justifyContent: "center",
    backgroundColor: "rgba(255,255,255,0.85)",
  },
  skipText: { color: color.text, fontWeight: "700" },
});
