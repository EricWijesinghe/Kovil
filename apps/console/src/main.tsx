import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import "./index.css";
import { applyDocumentLocale } from "./i18n/useT";
import { BootError } from "./ui/BootError";

applyDocumentLocale();

const root = createRoot(document.getElementById("root")!);
// Dynamic import: invalid env throws while App's module graph evaluates; render that error instead of a blank page.
import("./App").then(
  ({ default: App }) => root.render(<StrictMode><App /></StrictMode>),
  (error: unknown) => root.render(<BootError error={error} />),
);
