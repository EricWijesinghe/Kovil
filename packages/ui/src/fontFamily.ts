/** Font family names by role. Native loads these via expo-font (apps/customer/src/fonts.ts); web via @font-face (apps/customer/app/+html.tsx). */
export const fontFamily = {
  body: { "400": "Pretendard-Regular", "600": "Pretendard-SemiBold", "700": "Pretendard-Bold", "800": "Pretendard-ExtraBold" },
  logoBrand: "Poppins-ExtraBold",
  logoTag: "Montserrat-Black",
} as const;

/** Wordmark text: lowercase "kovil" brand and "STYLE" tag line. Single source for the lockup. */
export const KOVIL_WORDMARK = { brand: "kovil", tag: "STYLE" } as const;
