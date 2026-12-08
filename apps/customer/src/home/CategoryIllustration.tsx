import { color, Icon, type IconName } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import Svg, { Defs, Ellipse, LinearGradient, Path, Rect, Stop } from "react-native-svg";

/** Glossy 3D-style category tile: original SVG blue squircle with a specular highlight, sparkle and white glyph. */
const SIZE = 56;
const ICON_SIZE = 26;
const SPARKLE = "M0,-7 L1.8,-1.8 L7,0 L1.8,1.8 L0,7 L-1.8,1.8 L-7,0 L-1.8,-1.8 Z";

export function CategoryIllustration({ id, name }: { id: string; name: IconName }) {
  const grad = `cat-${id}-body`;
  const shine = `cat-${id}-shine`;
  return (
    <View style={styles.wrap} accessible={false}>
      <Svg width={SIZE} height={SIZE} viewBox="0 0 56 56" style={StyleSheet.absoluteFill}>
        <Defs>
          <LinearGradient id={grad} x1="0" y1="0" x2="0.3" y2="1">
            <Stop offset="0" stopColor="#7CB8FF" />
            <Stop offset="0.45" stopColor="#2F6FEB" />
            <Stop offset="1" stopColor="#1E4FC4" />
          </LinearGradient>
          <LinearGradient id={shine} x1="0" y1="0" x2="0" y2="1">
            <Stop offset="0" stopColor="#FFFFFF" stopOpacity="0.85" />
            <Stop offset="1" stopColor="#FFFFFF" stopOpacity="0" />
          </LinearGradient>
        </Defs>
        <Ellipse cx="28" cy="50" rx="18" ry="3.5" fill={color.action.text} fillOpacity="0.18" />
        <Rect x="4" y="3" width="48" height="48" rx="16" fill={`url(#${grad})`} />
        <Ellipse cx="22" cy="14" rx="15" ry="8" fill={`url(#${shine})`} />
        <Path transform="translate(45 10)" d={SPARKLE} fill={color.sparkle.bg} />
      </Svg>
      <View style={styles.glyph}>
        <Icon name={name} size={ICON_SIZE} color="#FFFFFF" />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { width: SIZE, height: SIZE },
  glyph: { position: "absolute", start: 0, end: 0, top: 0, bottom: 0, alignItems: "center", justifyContent: "center" },
});
