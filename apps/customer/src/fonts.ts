import pretendardRegular from "../assets/fonts/Pretendard-Regular.otf";
import pretendardSemiBold from "../assets/fonts/Pretendard-SemiBold.otf";
import pretendardBold from "../assets/fonts/Pretendard-Bold.otf";
import pretendardExtraBold from "../assets/fonts/Pretendard-ExtraBold.otf";
import poppinsExtraBold from "../assets/fonts/Poppins-ExtraBold.ttf";
import montserratBlack from "../assets/fonts/Montserrat-Black.ttf";

// Bundled brand faces, registered by family name. Native loads them with expo-font (app/_layout.tsx);
// web skips this map so the browser fetches only the woff2 faces it uses (@font-face in app/+html.tsx, src/webFontFaces.ts).
export const KOVIL_FONT_ASSETS = {
  "Pretendard-Regular": pretendardRegular,
  "Pretendard-SemiBold": pretendardSemiBold,
  "Pretendard-Bold": pretendardBold,
  "Pretendard-ExtraBold": pretendardExtraBold,
  "Poppins-ExtraBold": poppinsExtraBold,
  "Montserrat-Black": montserratBlack,
} as const;
