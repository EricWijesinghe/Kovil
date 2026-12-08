import { useEffect, useId } from "react";
import { Platform, type StyleProp, type ViewStyle } from "react-native";
import Svg, { ClipPath, Defs, G, Path, type PathProps } from "react-native-svg";
import Animated, { cancelAnimation, Easing, useAnimatedProps, useReducedMotion, useSharedValue, withRepeat, withTiming } from "react-native-reanimated";
import { ensureWebStyle } from "./webDefs";
import { FILL_MS, surfaceY, WAVE_AMPLITUDE, WAVE_PERIOD_MS, wavePath } from "./liquidFillMath";
import { ICON_GRID, ICON_PATHS } from "./icons/paths";

const AnimPath = Animated.createAnimatedComponent(Path);
const DRIFT_CSS = `@keyframes kovil-liquid-drift { from { translate: 0 0; } to { translate: -${ICON_GRID}px 0; } }`;

export interface LiquidFillProps {
  /** Fill fraction 0..1. Rises on increase, drains on decrease. */
  readonly level: number;
  /** Glyph whose interior is filled (its first closed shape). Draw the outline on top with Icon. */
  readonly shape: "heart" | "bag";
  readonly size?: number;
  readonly color: string;
  readonly style?: StyleProp<ViewStyle>;
}

/**
 * Liquid fill clipped to a glyph: a wavy surface rises to `level` inside the shape. Native runs on
 * Reanimated; web runs on CSS transform and keyframes. Reduced motion: the level changes instantly
 * and the surface stops drifting.
 */
export function LiquidFill({ level, shape, size = ICON_GRID, color, style }: LiquidFillProps) {
  const reduced = !!useReducedMotion();
  const clipId = `kovil-fill-${useId().replace(/[^a-zA-Z0-9]/g, "")}`;
  const clipD = ICON_PATHS[shape].d[0] ?? "";
  const body = Platform.OS === "web"
    ? <WebLiquid level={level} color={color} reduced={reduced} />
    : <NativeLiquid level={level} color={color} reduced={reduced} />;
  return (
    <Svg width={size} height={size} viewBox={`0 0 ${ICON_GRID} ${ICON_GRID}`} style={style}>
      <Defs>
        <ClipPath id={clipId}>
          <Path d={clipD} />
        </ClipPath>
      </Defs>
      <G clipPath={`url(#${clipId})`}>{body}</G>
    </Svg>
  );
}

function NativeLiquid({ level, color, reduced }: { level: number; color: string; reduced: boolean }) {
  const fill = useSharedValue(level);
  const phase = useSharedValue(0);

  useEffect(() => {
    fill.value = withTiming(level, { duration: reduced ? 0 : FILL_MS });
  }, [level, reduced, fill]);

  useEffect(() => {
    if (reduced) return undefined;
    phase.value = withRepeat(withTiming(1, { duration: WAVE_PERIOD_MS, easing: Easing.linear }), -1, false);
    return () => cancelAnimation(phase);
  }, [reduced, phase]);

  const props = useAnimatedProps(() => ({
    d: wavePath({
      width: ICON_GRID,
      surfaceY: surfaceY(fill.value, ICON_GRID),
      bottomY: ICON_GRID,
      amplitude: ICON_GRID * WAVE_AMPLITUDE,
      phase: phase.value,
    }),
  }));
  return <AnimPath animatedProps={props} fill={color} />;
}

function WebLiquid({ level, color, reduced }: { level: number; color: string; reduced: boolean }) {
  ensureWebStyle("kovil-liquid-drift", DRIFT_CSS);
  // Two periods wide so a one-period CSS slide loops seamlessly. Surface sits at mid-height; the group
  // translates it to the level, so the CSS transition does the rise and drain.
  const d = wavePath({
    width: 2 * ICON_GRID,
    period: ICON_GRID,
    surfaceY: ICON_GRID / 2,
    bottomY: 2 * ICON_GRID,
    amplitude: ICON_GRID * WAVE_AMPLITUDE,
    phase: 0,
    samples: 48,
  });
  const lift = ICON_GRID * (0.5 - level);
  const drift = reduced ? {} : {
    animationName: "kovil-liquid-drift",
    animationDuration: `${WAVE_PERIOD_MS}ms`,
    animationTimingFunction: "linear",
    animationIterationCount: "infinite",
  } as unknown as PathProps["style"]; // web-only CSS animation; react-native-svg types omit it
  return (
    <G style={{ transform: `translateY(${lift}px)`, transition: reduced ? "none" : `transform ${FILL_MS}ms ease-out` }}>
      <Path d={d} fill={color} style={drift} />
    </G>
  );
}
