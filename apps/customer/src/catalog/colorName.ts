import { color } from "@kovil/ui";
import type { Variant } from "../api/types";

/** Dot colour per standard colour code (ColorStandard on the backend). Free names have no dot. */
export const COLOR_DOT: Record<string, string> = {
  black: color.ink,
  white: "#FFFFFF",
  grey: "#9E9E9E",
  navy: "#1F2A44",
  beige: "#D8C3A5",
  brown: "#6B4423",
  red: "#D32F2F",
  pink: "#F4A6C1",
  blue: "#1E63D6",
  green: "#2E7D32",
  yellow: "#F2C94C",
  ivory: "#FFFFF0",
};

export function colorDotOf(colorCode: string | null | undefined): string | undefined {
  return colorCode ? COLOR_DOT[colorCode] : undefined;
}

/** Standard colours show the buyer's-language name (pdp.color.<code>); free names show as the seller typed them. */
export function colorLabelOf(variant: Pick<Variant, "color" | "colorCode">, translate: (key: string) => string): string {
  if (!variant.colorCode || !COLOR_DOT[variant.colorCode]) return variant.color;
  return translate(`pdp.color.${variant.colorCode}`);
}
