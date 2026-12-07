import { Glass, Txt, DURATION, motionDuration, space } from "@kovil/ui";
import { useEffect, useRef, useState } from "react";
import { AccessibilityInfo, Animated } from "react-native";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { getSizeRecommendation, type SizeRecommendation } from "./fitApi";
import { describeRecommendation } from "./fitProfile";

/** PDP badge: "Recommended: M, 82% of similar buyers kept it". Hidden for guests and on error. */
export function SizeRecommendationBadge({ productId, locale }: { productId: string; locale: string }) {
  const { t } = useT();
  const { token } = useSession();
  const [rec, setRec] = useState<SizeRecommendation | undefined>(undefined);
  const [reduced, setReduced] = useState(false);
  const opacity = useRef(new Animated.Value(0)).current;

  useEffect(() => {
    let live = true;
    AccessibilityInfo.isReduceMotionEnabled().then((on) => { if (live) setReduced(on); }).catch(() => undefined);
    return () => { live = false; };
  }, []);

  useEffect(() => {
    if (!token) return;
    let live = true;
    getSizeRecommendation(token, productId, locale)
      .then((r) => { if (live) setRec(r); })
      .catch(() => {
        // shortcut: size badge is supplementary; on failure it stays hidden instead of showing an error.
      });
    return () => { live = false; };
  }, [token, productId, locale]);

  useEffect(() => {
    if (!rec) return;
    Animated.timing(opacity, { toValue: 1, duration: motionDuration(reduced, DURATION.base), useNativeDriver: true }).start();
  }, [rec, reduced, opacity]);

  if (!token || !rec) return null;
  const line = describeRecommendation(rec);
  return (
    <Animated.View style={{ opacity }}>
      <Glass style={{ padding: space.md }}>
        <Txt variant="body" accessibilityRole="text">{t(line.key, line.args)}</Txt>
      </Glass>
    </Animated.View>
  );
}
