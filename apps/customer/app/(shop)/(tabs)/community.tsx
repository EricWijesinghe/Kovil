import { LargeTitle, Screen, useScrollOffset } from "@kovil/ui";
import { useT } from "../../../src/i18n";
import { LanguageChip } from "../../../src/i18n/LanguageSheet";
import { CommunityFeed } from "../../../src/community/CommunityFeed";
import { useSession } from "../../../src/session/SessionProvider";

/** Community tab: OOTD grid and questions. Guests see the same feed with a sign-in prompt. */
export default function CommunityScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { scrollY, onScroll } = useScrollOffset();
  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("community.title")}</LargeTitle>
      <LanguageChip />
      <CommunityFeed token={token ?? null} />
    </Screen>
  );
}
