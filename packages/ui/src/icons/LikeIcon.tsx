import { useEffect } from "react";
import Svg, { Circle, ClipPath, Defs, Path, Rect, G } from "react-native-svg";
import Animated, { useAnimatedProps, useAnimatedStyle, useReducedMotion, useSharedValue, withSequence, withSpring, withTiming, type SharedValue } from "react-native-reanimated";
import { burstDroplets, fillLevel, motionProgress } from "./motion-math";
import { ICON_GRID, ICON_PATHS, ICON_STROKE } from "./paths";

const AnimRect = Animated.createAnimatedComponent(Rect);
const AnimCircle = Animated.createAnimatedComponent(Circle);
const HEART = ICON_PATHS.heart.d[0] ?? "";
const DROPS = 6;
const CENTER = ICON_GRID / 2;
const FILL_MS = 520;
const DROP_MS = 460;

export interface LikeIconProps {
  readonly liked: boolean;
  readonly size?: number;
  /** Colour of the liquid fill and droplets. */
  readonly fill: string;
  /** Colour of the outline when empty. */
  readonly stroke: string;
}

/**
 * Wishlist heart. Liked: liquid rises from the bottom of the heart, a droplet burst flies out, and the
 * whole glyph springs. Unliked: the liquid drains. Reduced motion: instant colour change, no burst.
 */
export function LikeIcon({ liked, size = 24, fill, stroke }: LikeIconProps) {
  const reduced = useReducedMotion();
  const level = useSharedValue(liked ? 1 : 0);
  const burst = useSharedValue(0);
  const pulse = useSharedValue(1);

  useEffect(() => {
    if (reduced) {
      level.value = liked ? 1 : 0;
      burst.value = 0;
      return;
    }
    level.value = withTiming(liked ? 1 : 0, { duration: FILL_MS });
    if (liked) {
      burst.value = 0;
      burst.value = withTiming(1, { duration: DROP_MS });
      pulse.value = withSequence(withSpring(1.22, { damping: 8, stiffness: 260 }), withSpring(1, { damping: 12, stiffness: 240 }));
    }
  }, [liked, reduced, level, burst, pulse]);

  const fillProps = useAnimatedProps(() => ({ y: ICON_GRID - ICON_GRID * fillLevel(level.value) }));
  const wrap = useAnimatedStyle(() => ({ transform: [{ scale: pulse.value }] }));

  return (
    <Animated.View style={[{ width: size, height: size }, wrap]}>
      <Svg width={size} height={size} viewBox={`0 0 ${ICON_GRID} ${ICON_GRID}`}>
        <Defs>
          <ClipPath id="kovil-heart-clip">
            <Path d={HEART} />
          </ClipPath>
        </Defs>
        <G clipPath="url(#kovil-heart-clip)">
          <AnimRect x={0} width={ICON_GRID} height={ICON_GRID} fill={fill} animatedProps={fillProps} />
        </G>
        <Path d={HEART} fill="none" stroke={liked ? fill : stroke} strokeWidth={ICON_STROKE} strokeLinejoin="round" />
        {Array.from({ length: DROPS }, (_, i) => (
          <Droplet key={i} index={i} progress={burst} color={fill} reduced={reduced} />
        ))}
      </Svg>
    </Animated.View>
  );
}

/** One droplet of the burst. Position and fade come from the pure `burstDroplets` curve. */
function Droplet({ index, progress, color, reduced }: { index: number; progress: SharedValue<number>; color: string; reduced: boolean }) {
  const props = useAnimatedProps(() => {
    const p = motionProgress(reduced, progress.value);
    const d = burstDroplets(DROPS, 13, p, { x: CENTER, y: CENTER })[index];
    const live = p > 0 && p < 1;
    return { cx: d?.x ?? CENTER, cy: d?.y ?? CENTER, opacity: live ? (d?.opacity ?? 0) : 0, r: 1.6 };
  });
  return <AnimCircle fill={color} animatedProps={props} />;
}
