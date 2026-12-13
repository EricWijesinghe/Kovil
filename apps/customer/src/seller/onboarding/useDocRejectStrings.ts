import { useEffect, useState } from "react";
import { useT } from "../../i18n";

/** S-02 rejected-document strings, loaded with the seller status screen rather than the eager dictionary. */
export function useDocRejectStrings(): boolean {
  const { addMessages } = useT();
  const [ready, setReady] = useState(false);
  useEffect(() => {
    let live = true;
    void Promise.all([
      import("@kovil/i18n/locales/pending/seller-doc-rejection.en.json"),
      import("@kovil/i18n/locales/pending/seller-doc-rejection.ko.json"),
    ]).then(([en, ko]) => {
      if (!live) return;
      addMessages([en.default], [ko.default]);
      setReady(true);
    });
    return () => {
      live = false;
    };
  }, [addMessages]);
  return ready;
}
