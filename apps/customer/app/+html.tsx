import { ScrollViewStyleReset } from "expo-router/html";
import type { PropsWithChildren } from "react";

// Document shell for the static web export: dark canvas behind every route so no white band shows during transitions.
export default function Root({ children }: PropsWithChildren) {
  return (
    <html lang="en" style={{ backgroundColor: "#07061A" }}>
      <head>
        <meta charSet="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1, shrink-to-fit=no" />
        <meta name="color-scheme" content="dark" />
        <ScrollViewStyleReset />
        <style>{"html,body{background:#07061A;color-scheme:dark}"}</style>
      </head>
      <body>{children}</body>
    </html>
  );
}
