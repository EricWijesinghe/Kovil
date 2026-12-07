import type { ReactNode } from "react";
import { Modal, Pressable, StyleSheet, View } from "react-native";
import Animated, { FadeIn, FadeOut, SlideInDown, SlideOutDown, useReducedMotion } from "react-native-reanimated";
import { Glass } from "./Glass";
import { DURATION, motionDuration } from "./motion";
import { radius, space } from "./tokens";

/** Bottom sheet over a scrim. Reduced motion: instant show/hide. Back/scrim tap calls onClose. */
export function GlassSheet({ visible, onClose, children }: {
  visible: boolean; onClose: () => void; children: ReactNode;
}) {
  const reduced = useReducedMotion();
  const ms = motionDuration(reduced, DURATION.base);
  return (
    <Modal visible={visible} transparent animationType="none" onRequestClose={onClose}>
      <Animated.View entering={reduced ? undefined : FadeIn.duration(ms)} exiting={reduced ? undefined : FadeOut.duration(ms)} style={styles.scrim}>
        <Pressable style={StyleSheet.absoluteFill} onPress={onClose} accessibilityRole="button" accessibilityLabel="Close" />
      </Animated.View>
      <Animated.View
        entering={reduced ? undefined : SlideInDown.duration(ms)}
        exiting={reduced ? undefined : SlideOutDown.duration(ms)}
        style={styles.anchor}
        pointerEvents="box-none"
        accessibilityViewIsModal
      >
        <Glass radius={radius.xl} strong style={styles.sheet}>
          <View style={styles.grab} />
          {children}
        </Glass>
      </Animated.View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  scrim: { ...StyleSheet.absoluteFillObject, backgroundColor: "rgba(7,6,26,0.55)" },
  anchor: { flex: 1, justifyContent: "flex-end" },
  sheet: { padding: space.lg, paddingBottom: space.xxl, gap: space.md, borderBottomLeftRadius: 0, borderBottomRightRadius: 0 },
  grab: { alignSelf: "center", width: 40, height: 4, borderRadius: 2, backgroundColor: "rgba(255,255,255,0.4)" },
});
