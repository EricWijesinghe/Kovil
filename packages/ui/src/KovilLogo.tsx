import Svg, { Path } from "react-native-svg";
import { color } from "./tokens";
import { KOVIL_LOGO_BRAND_PATH, KOVIL_LOGO_TAG_PATH, KOVIL_LOGO_VIEWBOX } from "./kovilLogoPaths";

export type KovilLogoVariant = "default" | "inverse";
export type KovilLogoProps = { variant?: KovilLogoVariant; width?: number };

// Wordmark as outlined glyph paths: logo C of the company logo board (브랜드/로고_시안.html), measured and outlined by
// scripts/brand-assets (OFL Poppins ExtraBold + Montserrat Black). Locked by scripts/logo-lock.
// No font load needed, so the mark never falls back to a serif. Inverse is for black or photo backgrounds.
export function KovilLogo({ variant = "default", width = 160 }: KovilLogoProps) {
  const inverse = variant === "inverse";
  return (
    <Svg
      width={width}
      height={width * (KOVIL_LOGO_VIEWBOX.height / KOVIL_LOGO_VIEWBOX.width)}
      viewBox={`0 0 ${KOVIL_LOGO_VIEWBOX.width} ${KOVIL_LOGO_VIEWBOX.height}`}
      accessibilityLabel="kovil STYLE"
      role="img"
    >
      <Path d={KOVIL_LOGO_BRAND_PATH} fill={color.brand.bg} />
      <Path d={KOVIL_LOGO_TAG_PATH} fill={inverse ? "#FFFFFF" : color.text} />
    </Svg>
  );
}
