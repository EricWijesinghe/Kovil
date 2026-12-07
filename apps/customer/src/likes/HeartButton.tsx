import { Ionicons } from "@expo/vector-icons";
import { color, Press, SPRING_PRESETS, Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet } from "react-native";
import Animated, { useAnimatedStyle, useReducedMotion, useSharedValue, withSequence, withSpring } from "react-native-reanimated";
import { useT } from "../i18n";
import { getLikeState, setLiked, type LikeState } from "./likesApi";
import { toggledCount } from "./likeMath";

/**
 * Wishlist heart for a product. Optimistic toggle, reverts on failure. Renders nothing for guests
 * (the wishlist needs an account). Reduced motion keeps the colour change, drops the pulse.
 */
export function HeartButton({ productId, token }: { productId: string; token: string | undefined }) {
  const { t } = useT();
  const reduced = useReducedMotion();
  const [state, setState] = useState<LikeState | null>(null);
  const [busy, setBusy] = useState(false);
  const pulse = useSharedValue(1);
  const pulseStyle = useAnimatedStyle(() => ({ transform: [{ scale: pulse.value }] }));

  useEffect(() => {
    if (!token) return;
    let alive = true;
    getLikeState(token, productId).then((s) => alive && setState(s)).catch(() => undefined);
    return () => { alive = false; };
  }, [token, productId]);

  if (!token || !state) return null;

  const toggle = async () => {
    if (busy) return;
    const next = !state.liked;
    const before = state;
    setState({ ...state, liked: next, likeCount: toggledCount(state.likeCount, next) });
    if (next && !reduced) pulse.value = withSequence(withSpring(1.25, SPRING_PRESETS.bouncy), withSpring(1, SPRING_PRESETS.snappy));
    setBusy(true);
    try {
      await setLiked(token, productId, next);
    } catch {
      setState(before);
    } finally {
      setBusy(false);
    }
  };

  const label = state.liked ? t("likes.heart.remove") : t("likes.heart.add");
  return (
    <Animated.View style={pulseStyle}>
      <Press
        onPress={() => void toggle()}
        accessibilityLabel={label}
        accessibilityState={{ checked: state.liked, busy, disabled: busy }}
        disabled={busy}
        style={styles.btn}
      >
        <Ionicons name={state.liked ? "heart" : "heart-outline"} size={20} color={state.liked ? color.rose : color.text} />
        <Txt variant="caption" dim>{String(state.likeCount)}</Txt>
      </Press>
    </Animated.View>
  );
}

const styles = StyleSheet.create({
  btn: { flexDirection: "row", alignItems: "center", gap: space.xs, paddingHorizontal: space.md, paddingVertical: space.sm },
});
