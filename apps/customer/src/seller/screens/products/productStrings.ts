import { useEffect, useState } from "react";
import { useT } from "../../../i18n";

/** Loads the seller product screens' copy (takedown, period discount, sold-out, list) into the dictionaries, off the home bundle. */
export function useProductStrings(): boolean {
  const { addMessages } = useT();
  const [ready, setReady] = useState(false);
  useEffect(() => {
    let live = true;
    void Promise.all([
      import("@kovil/i18n/locales/pending/seller-autoapproval-takedown.en.json"),
      import("@kovil/i18n/locales/pending/seller-autoapproval-takedown.ko.json"),
      import("@kovil/i18n/locales/pending/seller-period-discount.en.json"),
      import("@kovil/i18n/locales/pending/seller-period-discount.ko.json"),
      import("@kovil/i18n/locales/pending/p2-seller-mobile-barcode-soldout-quickreg.en.json"),
      import("@kovil/i18n/locales/pending/p2-seller-mobile-barcode-soldout-quickreg.ko.json"),
      import("@kovil/i18n/locales/pending/seller-product-list.en.json"),
      import("@kovil/i18n/locales/pending/seller-product-list.ko.json"),
    ]).then(([tkEn, tkKo, dEn, dKo, soEn, soKo, lEn, lKo]) => {
      if (!live) return;
      addMessages([tkEn.default, dEn.default, soEn.default, lEn.default], [tkKo.default, dKo.default, soKo.default, lKo.default]);
      setReady(true);
    });
    return () => {
      live = false;
    };
  }, [addMessages]);
  return ready;
}
