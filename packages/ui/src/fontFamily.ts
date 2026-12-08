/** Font families by role (ADR-030 rev.6). Logo faces are bundled for the SVG wordmark; body uses Pretendard. */
export const fontFamily = {
  logoBrand: "Poppins",
  logoTag: "Montserrat",
  body: "Pretendard",
} as const;

/** Wordmark text: lowercase "kovil" brand and "STYLE" tag line. Single source for the lockup. */
export const KOVIL_WORDMARK = { brand: "kovil", tag: "STYLE" } as const;
