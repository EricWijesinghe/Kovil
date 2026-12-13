import { color, formatKrw, radius, space, Txt } from "@kovil/ui";
import { useMemo, useRef, useState } from "react";
import { I18nManager, PanResponder, StyleSheet, View } from "react-native";
import { moveThumb, positionOf, valueAt, type BudgetRange } from "./budgetRange";

const THUMB = 24;
const TRACK = 4;

/** Two-thumb budget slider (prototype c-quiz-4 "Drag to set a range."). Values snap to ₩10,000. */
export function BudgetSlider({ value, onChange, minLabel, maxLabel }: {
  value: BudgetRange; onChange: (next: BudgetRange) => void; minLabel: string; maxLabel: string;
}) {
  const [width, setWidth] = useState(0);
  const usable = Math.max(0, width - THUMB);
  const latest = useRef(value);
  latest.current = value;
  const onChangeRef = useRef(onChange);
  onChangeRef.current = onChange;

  // Responders read the latest range through refs, so they are rebuilt only when the track width changes.
  const handlers = useMemo(() => {
    const make = (thumb: "min" | "max") => {
      let startX = 0;
      return PanResponder.create({
        onStartShouldSetPanResponder: () => true,
        onMoveShouldSetPanResponder: () => true,
        onPanResponderGrant: () => {
          const r = latest.current;
          startX = positionOf(thumb === "min" ? r.minKrw : r.maxKrw) * usable;
        },
        onPanResponderMove: (_e, g) => {
          const dx = I18nManager.isRTL ? -g.dx : g.dx;
          onChangeRef.current(moveThumb(latest.current, thumb, valueAt(startX + dx, usable)));
        },
      });
    };
    return { min: make("min"), max: make("max") };
  }, [usable]);

  const from = positionOf(value.minKrw) * usable;
  const to = positionOf(value.maxKrw) * usable;
  return (
    <View style={styles.wrap}>
      <View style={styles.area} onLayout={(e) => setWidth(e.nativeEvent.layout.width)}>
        <View style={styles.track} />
        <View style={[styles.fill, { start: from + THUMB / 2, width: Math.max(0, to - from) }]} />
        <View {...handlers.min.panHandlers} style={[styles.thumb, { start: from }]} accessibilityRole="adjustable"
          accessibilityLabel={minLabel} accessibilityValue={{ text: formatKrw(value.minKrw) }} />
        <View {...handlers.max.panHandlers} style={[styles.thumb, { start: to }]} accessibilityRole="adjustable"
          accessibilityLabel={maxLabel} accessibilityValue={{ text: formatKrw(value.maxKrw) }} />
      </View>
      <View style={styles.values}>
        <Txt variant="bodyLg">{formatKrw(value.minKrw)}</Txt>
        <Txt variant="bodyLg">{formatKrw(value.maxKrw)}</Txt>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  area: { height: THUMB + space.md, justifyContent: "center" },
  track: { position: "absolute", start: THUMB / 2, end: THUMB / 2, height: TRACK, borderRadius: radius.pill, backgroundColor: color.line },
  fill: { position: "absolute", height: TRACK, borderRadius: radius.pill, backgroundColor: color.brand.bg },
  thumb: {
    position: "absolute",
    width: THUMB,
    height: THUMB,
    borderRadius: THUMB / 2,
    backgroundColor: color.light.bg,
    borderWidth: 2,
    borderColor: color.brand.bg,
  },
  values: { flexDirection: "row", justifyContent: "space-between" },
});
