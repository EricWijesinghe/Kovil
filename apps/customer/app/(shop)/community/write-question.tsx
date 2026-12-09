import { LargeTitle, Screen, useScrollOffset } from "@kovil/ui";
import { useRouter } from "expo-router";
import { useEffect } from "react";
import { WritePost } from "../../../src/community/WritePost";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { signInHref } from "../../../src/auth/loginGate";

/** Ask a question in the community. Guests are sent to sign-in and return here after it (C-04). */
export default function WriteRoute() {
  const { t } = useT();
  const router = useRouter();
  const { token } = useSession();
  const { scrollY, onScroll } = useScrollOffset();
  useEffect(() => {
    if (!token) router.replace(signInHref("/(shop)/community/write-question"));
  }, [token, router]);
  return (
    <Screen onScroll={onScroll}>
      <LargeTitle scrollY={scrollY}>{t("community.tab")}</LargeTitle>
      {token ? <WritePost kind="QUESTION" token={token} /> : null}
    </Screen>
  );
}
