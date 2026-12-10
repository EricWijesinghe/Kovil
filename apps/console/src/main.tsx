import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "./index.css";
import { applyDocumentLocale, LOCALE } from "./i18n/useT";
import { ensureLocale } from "./i18n";
import { BootError } from "./ui/BootError";

applyDocumentLocale();

const root = createRoot(document.getElementById("root")!);
// Dynamic import: invalid env throws while App's module graph evaluates; render that error instead of a blank page.
ensureLocale(LOCALE).then(() => import("./App")).then(
  ({ default: App }) => root.render(<StrictMode><App /></StrictMode>),
  (error: unknown) => root.render(<BootError error={error} />),
);
