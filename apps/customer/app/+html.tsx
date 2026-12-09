import { ScrollViewStyleReset, useServerDocumentContext } from "expo-router/html";
import type { ReactNode } from "react";
import { KOVIL_WEB_FONT_FACES } from "../src/webFontFaces";

const FONT_FACE_CSS = KOVIL_WEB_FONT_FACES.map(
  ([family, file, weight]) => `@font-face{font-family:"${family}";src:url("/fonts/${file}") format("woff2");font-weight:${weight};font-display:swap}`,
).join("");

// Web document head (ADR-030 rev.7): always light, white browser chrome, install manifest and icon.
// headNodes and bodyNodes carry the router's preloads and entry scripts; a custom root must render both or the app never hydrates.
export default function Root({ children }: { children: ReactNode }) {
  const { headNodes, bodyNodes } = useServerDocumentContext();
  return (
    <html lang="en">
      <head>
        <meta charSet="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no, viewport-fit=cover" />
        <meta name="color-scheme" content="light" />
        <meta name="theme-color" content="#FFFFFF" />
        <meta name="apple-mobile-web-app-capable" content="yes" />
        <link rel="manifest" href="/manifest.webmanifest" />
        <link rel="icon" href="/icon.svg" type="image/svg+xml" />
        <link rel="apple-touch-icon" href="/icon.svg" />
        <style dangerouslySetInnerHTML={{ __html: `:root{color-scheme:light}${FONT_FACE_CSS}` }} />
        <ScrollViewStyleReset />
        {headNodes}
      </head>
      <body>
        {children}
        {bodyNodes}
      </body>
    </html>
  );
}
