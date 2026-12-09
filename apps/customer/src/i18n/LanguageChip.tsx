import { Chip } from "@kovil/ui";
import { lazy, Suspense, useState } from "react";
import { useT } from "./index";

// The sheet and its row list load on first tap, keeping the eager home bundle under budget.
const LanguageSheet = lazy(() => import("./LanguageSheet").then((m) => ({ default: m.LanguageSheet })));

/** Header chip with the current language code (EN, KO...); tapping it opens the language sheet. */
export function LanguageChip() {
  const { locale } = useT();
  const [open, setOpen] = useState(false);
  return (
    <>
      <Chip label={(locale.split("-")[0] ?? locale).toUpperCase()} onPress={() => setOpen(true)} />
      {open ? (
        <Suspense fallback={null}>
          <LanguageSheet visible onClose={() => setOpen(false)} />
        </Suspense>
      ) : null}
    </>
  );
}
