import { useEffect, useState } from "react";
import { useT } from "../i18n";

/**
 * Seller sold-out, cancel-request and chat strings. Loaded with the seller screens, not the eager
 * dictionary, so the customer home bundle stays inside its budget (check-web-bundle-budget).
 */
export function useSellerStrings(): boolean {
  const { addMessages } = useT();
  const [ready, setReady] = useState(false);
  useEffect(() => {
    let live = true;
    void Promise.all([
      import("@kovil/i18n/locales/pending/p2-seller-soldout-cancel-chat.en.json"),
      import("@kovil/i18n/locales/pending/p2-seller-soldout-cancel-chat.ko.json"),
      import("@kovil/i18n/locales/pending/p2-seller-mobile-chat-claims.en.json"),
      import("@kovil/i18n/locales/pending/p2-seller-mobile-chat-claims.ko.json"),
    ]).then(([soldEn, soldKo, chatEn, chatKo]) => {
      if (!live) return;
      addMessages([soldEn.default, chatEn.default], [soldKo.default, chatKo.default]);
      setReady(true);
    });
    return () => {
      live = false;
    };
  }, [addMessages]);
  return ready;
}
