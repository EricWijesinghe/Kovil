import type { ReactNode } from "react";
import { useEffect, useMemo, useRef } from "react";
import { Modal, PanResponder, Pressable, StyleSheet, View } from "react-native";
import Animated, { FadeIn, FadeOut, useAnimatedStyle, useReducedMotion, useSharedValue, withSpring, withTiming } from "react-native-reanimated";
import { Glass } from "./Glass";
import { DURATION, SPRING_PRESETS, shouldDismissSheet, sheetDragOffset } from "./motion";
import { sheetEntering, sheetExiting } from "./transitions";
import { color, radius, space } from "./tokens";

/**
 * Bottom sheet over a scrim. Spring physics; drag down past 35 % of its height (or flick) to dismiss, otherwise it
 * springs back. Reduced motion fades and snaps. Back/scrim tap calls onClose.
 */
export function GlassSheet({ visible, onClose, children }: {
  visible: boolean; onClose: () => void; children: ReactNode;
}) {
  const reduced = useReducedMotion();
  const ms = reduced ? DURATION.fast : DURATION.base;
  const drag = useSharedValue(0);
  const height = useRef(0);
  const dragStyle = useAnimatedStyle(() => ({ transform: [{ translateY: drag.value }] }));

  useEffect(() => { if (visible) drag.value = 0; }, [visible, drag]);

  const pan = useMemo(() => PanResponder.create({
    onMoveShouldSetPanResponder: (_, g) => g.dy > 4 && Math.abs(g.dy) > Math.abs(g.dx),
    onPanResponderMove: (_, g) => { drag.value = sheetDragOffset(g.dy); },
    onPanResponderRelease: (_, g) => {
      if (shouldDismissSheet(g.dy, g.vy, height.current)) {
        onClose();
        return;
      }
      drag.value = reduced ? withTiming(0, { duration: DURATION.fast }) : withSpring(0, SPRING_PRESETS.smooth);
    },
  }), [drag, onClose, reduced]);

  return (
    <Modal visible={visible} transparent animationType="none" onRequestClose={onClose}>
      <Animated.View entering={FadeIn.duration(ms)} exiting={FadeOut.duration(ms)} style={styles.scrim}>
        <Pressable style={StyleSheet.absoluteFill} onPress={onClose} accessibilityRole="button" accessibilityLabel="Close" />
      </Animated.View>
      <Animated.View
        entering={sheetEntering(reduced)}
        exiting={sheetExiting(reduced)}
        style={styles.anchor}
        pointerEvents="box-none"
        accessibilityViewIsModal
      >
        <Animated.View style={dragStyle} onLayout={(e) => { height.current = e.nativeEvent.layout.height; }} {...pan.panHandlers}>
          <Glass radius={radius.xl} strong style={styles.sheet}>
            <View style={styles.grab} />
            {children}
          </Glass>
        </Animated.View>
      </Animated.View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  scrim: { position: "absolute", top: 0, right: 0, bottom: 0, left: 0, backgroundColor: color.scrim },
  anchor: { flex: 1, justifyContent: "flex-end" },
  sheet: { padding: space.lg, paddingBottom: space.xxl, gap: space.md, borderBottomLeftRadius: 0, borderBottomRightRadius: 0 },
  grab: { alignSelf: "center", width: 36, height: 5, borderRadius: 3, backgroundColor: "rgba(60,60,67,0.3)" },
});
