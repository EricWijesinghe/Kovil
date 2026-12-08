import Svg, { Text as SvgText } from "react-native-svg";
import { color } from "./tokens";
import { fontFamily, KOVIL_WORDMARK } from "./fontFamily";

export type KovilLogoVariant = "default" | "inverse";
export type KovilLogoProps = { variant?: KovilLogoVariant; width?: number };

// Wordmark: "kovil" in Poppins ExtraBold (Kovil Pink), "STYLE" in Montserrat Black, letter-spaced (ADR-030 rev.6).
// Text-based SVG so the mark scales crisply and needs no raster asset. Inverse is for black or photo backgrounds.
export function KovilLogo({ variant = "default", width = 160 }: KovilLogoProps) {
  const inverse = variant === "inverse";
  return (
    <Svg width={width} height={width * (64 / 200)} viewBox="0 0 200 64" accessibilityLabel="kovil STYLE" role="img">
      <SvgText x="100" y="42" textAnchor="middle" fontFamily={fontFamily.logoBrand} fontWeight="800" fontSize="44" letterSpacing="-1.5" fill={color.brand.bg}>
        {KOVIL_WORDMARK.brand}
      </SvgText>
      <SvgText x="100" y="60" textAnchor="middle" fontFamily={fontFamily.logoTag} fontWeight="900" fontSize="12" letterSpacing="7" fill={inverse ? "#FFFFFF" : color.text}>
        {KOVIL_WORDMARK.tag}
      </SvgText>
    </Svg>
  );
}
