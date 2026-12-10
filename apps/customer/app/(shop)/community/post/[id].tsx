import { LargeTitle, Screen, useScrollOffset } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { PostDetail } from "../../../../src/community/PostDetail";
import { useT } from "../../../../src/i18n";
import { useSession } from "../../../../src/session/SessionProvider";

/** Community post detail. Guests can read; actions route them to sign-in. `earned` is set right after posting. */
export default function PostScreen() {
  const { t } = useT();
  const { id, earned } = useLocalSearchParams<{ id: string; earned?: string }>();
  const { token } = useSession();
  const { scrollY, onScroll } = useScrollOffset();
  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("community.post.title")}</LargeTitle>
      <PostDetail id={id} token={token ?? null} earned={earned ? Number(earned) : undefined} />
    </Screen>
  );
}
