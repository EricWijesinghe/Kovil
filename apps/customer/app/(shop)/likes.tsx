import { LargeTitle, Screen, useScrollOffset } from "@kovil/ui";
import { useT } from "../../src/i18n";
import { LikesList } from "../../src/likes/LikesList";
import { useSession } from "../../src/session/SessionProvider";

/** Likes tab: the buyer's wishlist. */
export default function LikesScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { scrollY, onScroll } = useScrollOffset();
  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("likes.title")}</LargeTitle>
      {token ? <LikesList token={token} /> : null}
    </Screen>
  );
}
