import { useEffect, useRef, useState } from "react";
import { Animated, Image, Linking, Modal, StyleSheet, Text, View } from "react-native";
import Svg, { Circle } from "react-native-svg";
import { useReducedMotion } from "react-native-reanimated";
import { Glass, Icon, Press, color, motionDuration, radius, space } from "@kovil/ui";
import { useT } from "../i18n";
import { recordLaunchEvent } from "./launchAdApi";
import { dayKey, secondsRemaining, type LaunchResponse } from "./launchAdLogic";
import { launchIdentity, writeHiddenKey } from "./launchAdStore";

const ENTER_MS = 320;
const TICK_MS = 250;
const RING_SIZE = 52;
const RING_STROKE = 4;
const RING_RADIUS = (RING_SIZE - RING_STROKE) / 2;
const RING_CIRCUMFERENCE = 2 * Math.PI * RING_RADIUS;

/** Full-screen creative. Skip enables after the countdown; close and skip both record an event. */
export function LaunchAdModal({ ad, onDone }: { ad: LaunchResponse; onDone: () => void }) {
  const { t } = useT();
  const [shownAt] = useState(() => Date.now());
  const [now, setNow] = useState(shownAt);
  const [hideToday, setHideToday] = useState(false);
  const enter = useRef(new Animated.Value(0)).current;
  const reduced = useReducedMotion() ?? false;
  const { deviceId } = launchIdentity(new Date());
  const left = secondsRemaining(shownAt, now, ad.countdownSeconds);

  useEffect(() => {
    recordLaunchEvent(ad.adId, deviceId, "IMPRESSION");
    const timer = setInterval(() => setNow(Date.now()), TICK_MS);
    return () => clearInterval(timer);
  }, [ad.adId, deviceId]);

  useEffect(() => {
    Animated.timing(enter, { toValue: 1, duration: motionDuration(reduced, ENTER_MS), useNativeDriver: true }).start();
  }, [enter, reduced]);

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
        <Glass radius={radius.lg} style={styles.card}>
          <Press onPress={tapCta} style={styles.media}>
            <Image source={{ uri: ad.mediaUrl }} style={styles.image} resizeMode="cover" accessibilityLabel={t("launchAd.label")} />
          </Press>
          <Text style={styles.badge}>{t("launchAd.label")}</Text>
          <Press
            accessibilityRole="checkbox"
            accessibilityState={{ checked: hideToday }}
            onPress={() => setHideToday((v) => !v)}
            style={styles.toggle}
          >
            <View style={[styles.box, hideToday && styles.boxOn]}>
              {hideToday ? <Icon name="check" size={14} color={color.text} /> : null}
            </View>
            <Text style={styles.toggleText}>{t("launchAd.hideToday")}</Text>
          </Press>
        </Glass>
        <Press
          accessibilityLabel={left > 0 ? t("launchAd.skipIn", { seconds: left }) : t("launchAd.skip")}
          disabled={left > 0}
          onPress={() => finish("SKIP")}
          style={styles.skip}
        >
          <Svg width={RING_SIZE} height={RING_SIZE} style={StyleSheet.absoluteFill}>
            <Circle cx={RING_SIZE / 2} cy={RING_SIZE / 2} r={RING_RADIUS} stroke="rgba(37,99,235,0.18)" strokeWidth={RING_STROKE} fill="rgba(255,255,255,0.85)" />
            <Circle
              cx={RING_SIZE / 2}
              cy={RING_SIZE / 2}
              r={RING_RADIUS}
              stroke={color.action.bg}
              strokeWidth={RING_STROKE}
              fill="none"
              strokeLinecap="round"
              strokeDasharray={`${RING_CIRCUMFERENCE} ${RING_CIRCUMFERENCE}`}
              strokeDashoffset={RING_CIRCUMFERENCE * (1 - left / Math.max(1, ad.countdownSeconds))}
              transform={`rotate(-90 ${RING_SIZE / 2} ${RING_SIZE / 2})`}
            />
          </Svg>
          <Text style={styles.skipText}>{left > 0 ? left : t("launchAd.skip")}</Text>
        </Press>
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
  toggle: { flexDirection: "row", alignItems: "center", gap: space.sm, paddingVertical: space.sm },
  toggleText: { color: color.text, fontSize: 15 },
  skip: {
    position: "absolute",
    top: space.xl,
    end: space.lg,
    width: RING_SIZE,
    height: RING_SIZE,
    borderRadius: RING_SIZE / 2,
    alignItems: "center",
    justifyContent: "center",
  },
  skipText: { color: color.action.text, fontWeight: "700", fontSize: 13 },
  box: { width: 20, height: 20, borderRadius: 6, borderWidth: 1.5, borderColor: color.action.text, alignItems: "center", justifyContent: "center" },
  boxOn: { backgroundColor: color.action.text },
});
