// Web @font-face list, pure data so the static +html.tsx render can import it (no asset require() in Node).
// Family names match KOVIL_FONT_ASSETS (src/fonts.ts); files live under public/fonts and are served at /fonts/*.
export const KOVIL_WEB_FONT_FACES = [
  ["Pretendard-Regular", "Pretendard-Regular.woff2", "400"],
  ["Pretendard-SemiBold", "Pretendard-SemiBold.woff2", "600"],
  ["Pretendard-Bold", "Pretendard-Bold.woff2", "700"],
  ["Pretendard-ExtraBold", "Pretendard-ExtraBold.woff2", "800"],
  ["Poppins-ExtraBold", "Poppins-ExtraBold.woff2", "800"],
  ["Montserrat-Black", "Montserrat-Black.woff2", "900"],
] as const;
