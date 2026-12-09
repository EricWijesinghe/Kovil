import Svg, { Path } from "react-native-svg";
import { color } from "./tokens";
import { KOVIL_LOGO_BRAND_PATH, KOVIL_LOGO_TAG_PATH } from "./kovilLogoPaths";

export type KovilLogoVariant = "default" | "inverse";
export type KovilLogoProps = { variant?: KovilLogoVariant; width?: number };

// Wordmark as outlined glyph paths (scripts/brand-assets/outline-logo.py, OFL Poppins ExtraBold + Montserrat Black).
// No font load needed, so the mark never falls back to a serif. Inverse is for black or photo backgrounds.
export function KovilLogo({ variant = "default", width = 160 }: KovilLogoProps) {
  const inverse = variant === "inverse";
  return (
    <Svg width={width} height={width * (64 / 200)} viewBox="0 0 200 64" accessibilityLabel="kovil STYLE" role="img">
      <Path d={KOVIL_LOGO_BRAND_PATH} fill={color.brand.bg} />
      <Path d={KOVIL_LOGO_TAG_PATH} fill={inverse ? "#FFFFFF" : color.text} />
    </Svg>
  );
}
