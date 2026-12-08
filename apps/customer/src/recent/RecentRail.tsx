import { router } from "expo-router";
import { useEffect, useState } from "react";
import type { ProductSummary } from "../api/types";
import { useT } from "../i18n";
import { Rail } from "../home/Rail";
import { useSession } from "../session/SessionProvider";
import { loadRecent, mergeGuestOnLogin } from "./recentSync";

const openProduct = (p: ProductSummary) => router.push(`/(shop)/product/${p.id}`);

/** "Keep shopping" rail on home. Non-critical: any failure hides the rail rather than the home screen. */
export function RecentRail({ title }: { title?: string }) {
  const { t, locale } = useT();
  const { token } = useSession();
  const [items, setItems] = useState<ProductSummary[]>([]);

  useEffect(() => {
    let alive = true;
    const run = async () => {
      if (token) await mergeGuestOnLogin(token, locale).catch(() => undefined); // local copy kept, retried on next mount
      const list = await loadRecent(token, locale);
      if (alive) setItems(list);
    };
    run().catch(() => {
      if (alive) setItems([]);
    });
    return () => {
      alive = false;
    };
  }, [token, locale]);

  return <Rail title={title ?? t("recent.keepShopping")} items={items} onOpen={openProduct} />;
}
