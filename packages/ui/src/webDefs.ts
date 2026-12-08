import type { ViewStyle } from "react-native";

/** Web-only CSS properties (backdropFilter, backgroundImage, animation*) are not in ViewStyle; react-native-web passes them through. */
export const webCss = (css: object): ViewStyle => css as ViewStyle;

/**
 * Web-only page defs, each injected once by id (idempotent, safe on every render). Native never calls these:
 * callers branch on Platform.OS first.
 */

/** Liquid edge: turbulence drifts slowly (SMIL), displacement bends the backdrop behind glass. */
const LIQUID_FILTER = `<svg width="0" height="0" style="position:absolute" aria-hidden="true" focusable="false">
  <filter id="kovil-liquid" x="0" y="0" width="100%" height="100%" color-interpolation-filters="sRGB">
    <feTurbulence type="fractalNoise" baseFrequency="0.012 0.02" numOctaves="2" seed="7" result="noise">
      <animate attributeName="baseFrequency" dur="14s" values="0.012 0.02;0.016 0.026;0.012 0.02" repeatCount="indefinite" />
    </feTurbulence>
    <feDisplacementMap in="SourceGraphic" in2="noise" scale="10" xChannelSelector="R" yChannelSelector="G" />
  </filter>
</svg>`;

/** Injects a <style> once. The id keys the block, so each component owns its own keyframes. */
export function ensureWebStyle(id: string, css: string): void {
  if (typeof document === "undefined" || document.getElementById(id)) return;
  const el = document.createElement("style");
  el.id = id;
  el.textContent = css;
  document.head.appendChild(el);
}

/** Injects the SVG liquid refraction filter once; glass references it by `url(#kovil-liquid)`. */
export function ensureLiquidFilter(): void {
  if (typeof document === "undefined" || document.getElementById("kovil-liquid-defs")) return;
  const holder = document.createElement("div");
  holder.id = "kovil-liquid-defs";
  holder.innerHTML = LIQUID_FILTER;
  document.body.appendChild(holder);
}
