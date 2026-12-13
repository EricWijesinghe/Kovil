/// <reference types="expo/types" />

// Font files are bundled with expo-font (src/fonts.ts); each import resolves to a Metro asset id.
declare module "*.otf" {
  const asset: number;
  export default asset;
}
declare module "*.ttf" {
  const asset: number;
  export default asset;
}
