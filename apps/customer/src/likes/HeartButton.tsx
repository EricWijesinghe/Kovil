import { color, Icon, LiquidFill, Press, Txt, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { useLoginGate } from "../auth/LoginSheet";
import { getLikeState, setLiked, type LikeState } from "./likesApi";
import { toggledCount } from "./likeMath";

/**
 * Wishlist heart for a product. Optimistic toggle, reverts on failure. Guests tap it to open the login
 * sheet instead (the wishlist needs an account, C-04). Liquid fill rises on like; reduced motion: instant.
 */
export function HeartButton({ productId, token }: { productId: string; token: string | undefined }) {
  const { t } = useT();
  const [state, setState] = useState<LikeState | null>(null);
  const [busy, setBusy] = useState(false);
  const requireLogin = useLoginGate();

  useEffect(() => {
    if (!token) return;
    let alive = true;
    getLikeState(token, productId).then((s) => alive && setState(s)).catch(() => undefined);
    return () => { alive = false; };
  }, [token, productId]);

  if (!token) {
    return (
      <Press onPress={() => requireLogin()} accessibilityLabel={t("likes.heart.add")} style={styles.btn}>
        <View style={styles.glyph}>
          <Icon name="heart" size={20} color={color.text} />
        </View>
      </Press>
    );
  }
  if (!state) return null;

  const toggle = async () => {
    if (busy) return;
    const next = !state.liked;
    const before = state;
    setState({ ...state, liked: next, likeCount: toggledCount(state.likeCount, next) });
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
    <Press
      onPress={() => void toggle()}
      accessibilityLabel={label}
      accessibilityState={{ checked: state.liked, busy, disabled: busy }}
      disabled={busy}
      style={styles.btn}
    >
      <View style={styles.glyph}>
        <LiquidFill level={state.liked ? 1 : 0} shape="heart" size={20} color={color.rose} style={styles.fill} />
        <Icon name="heart" size={20} color={color.text} />
      </View>
      <Txt variant="caption" dim>{String(state.likeCount)}</Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  btn: { flexDirection: "row", alignItems: "center", gap: space.xs, paddingHorizontal: space.md, paddingVertical: space.sm },
  glyph: { width: 20, height: 20 },
  fill: { position: "absolute", start: 0, top: 0 },
});
