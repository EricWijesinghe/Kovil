import { Press, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { followStore, type StoreFollowState } from "../api/coupons";
import { useT } from "../i18n";

/** Store header Follow pill, with the follow-coupon line while the buyer is not following yet. */
export function FollowStoreButton({ storeId, token, initial }: {
  storeId: string;
  token: string | null;
  initial?: StoreFollowState;
}) {
  const { t } = useT();
  const [state, setState] = useState<StoreFollowState>(initial ?? { following: false, followCoupon: null });
  const [busy, setBusy] = useState(false);

  const toggle = async () => {
    if (!token || busy) return;
    setBusy(true);
    try {
      setState(await followStore(token, storeId, !state.following));
    } catch {
      // shortcut: failed follow keeps the current state; no inline error until the follow endpoint is wired.
    } finally {
      setBusy(false);
    }
  };

  const line = !state.following && state.followCoupon
    ? t("coupon.follow.line", { amount: formatKrw(state.followCoupon.valueKrw) })
    : null;

  return (
    <View style={{ gap: space.xs, alignItems: "flex-start" }}>
      <Press onPress={() => void toggle()} accessibilityRole="button" accessibilityState={{ selected: state.following, busy }} accessibilityLabel={state.following ? t("coupon.follow.following") : t("coupon.follow.follow")}>
        <View style={{ borderRadius: radius.pill, borderWidth: 1, borderColor: state.following ? color.solidGlassBorder : color.savings.bg, backgroundColor: state.following ? color.solidGlass : color.savings.bg, paddingHorizontal: space.lg, paddingVertical: space.xs }}>
          <Txt variant="caption" tone={state.following ? color.text : color.savings.onBg} style={{ fontWeight: "700" }}>
            {state.following ? t("coupon.follow.following") : t("coupon.follow.follow")}
          </Txt>
        </View>
      </Press>
      {line ? <Txt variant="caption" tone={color.savings.text}>{line}</Txt> : null}
    </View>
  );
}
