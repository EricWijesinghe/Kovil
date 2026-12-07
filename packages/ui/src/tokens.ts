// Mirrors packages/ui/tokens.json (ADR-030). Keep in sync; tokens.test.mjs guards the anchor values.
/**
 * Kovil Glass. Cool aurora base (trust) + saffron for price and CTA (dark surfaces only, ADR-030).
 * Text on glass always sits on a scrim dark enough for >= 4.5:1 contrast.
 */
export const color = {
  ink: "#07061A",
  night: "#14103A",
  aurora: ["#1B1446", "#251A63", "#123E73", "#0FB5AE"] as const,
  blobs: ["#7C5CFF", "#0FB5AE", "#FF7A59", "#FF4FA3"] as const,
  saffron: "#FFB547",
  saffronDeep: "#FF8A3D",
  teal: "#19D3C5",
  rose: "#FF6B8B",
  success: "#3DDC97",
  danger: "#FF5A6E",
  text: "#FFFFFF",
  textDim: "rgba(255,255,255,0.74)",
  textFaint: "rgba(255,255,255,0.52)",
  glass: "rgba(255,255,255,0.10)",
  glassStrong: "rgba(255,255,255,0.18)",
  glassBorder: "rgba(255,255,255,0.22)",
  scrim: "rgba(7,6,26,0.55)",
  solidGlass: "#221B52",
  solidGlassBorder: "#3B3380",
} as const;

export const gradient = {
  cta: [color.saffron, color.saffronDeep] as const,
  sheen: ["rgba(255,255,255,0.28)", "rgba(255,255,255,0.04)", "rgba(255,255,255,0)"] as const,
  tiles: [
    ["#7C5CFF", "#3A2BB8"],
    ["#19D3C5", "#0B6C8A"],
    ["#FF8A3D", "#E2366F"],
    ["#3DDC97", "#127D6A"],
    ["#FF4FA3", "#7C2BD9"],
  ] as const,
};

export const radius = { sm: 12, md: 20, lg: 28, xl: 36, pill: 999 } as const;
export const space = { xs: 4, sm: 8, md: 12, lg: 16, xl: 24, xxl: 32 } as const;
export const font = { caption: 12, body: 15, bodyLg: 17, title: 22, display: 34, price: 20 } as const;
export const blur = { glass: 28 } as const;
