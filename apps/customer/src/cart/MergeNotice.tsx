import { useSession } from "../session/SessionProvider";
import { Toast } from "../components/Toast";
import { useT } from "../i18n";
import { useCart } from "./CartProvider";

/** Welcome notice after a guest cart merges into the account cart (C-04, prototype c-home-back). */
export function MergeNotice() {
  const { t } = useT();
  const { me } = useSession();
  const { mergedCount, dismissMerge } = useCart();
  const message = mergedCount === null ? null : me?.name
    ? t("cart.merge.welcome", { name: me.name, count: mergedCount })
    : t("cart.merge.welcomeAnon", { count: mergedCount });
  return <Toast message={message} onDone={dismissMerge} />;
}
