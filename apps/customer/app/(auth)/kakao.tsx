import { Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { signInWithKakao } from "../../src/api/auth";
import { KAKAO_REDIRECT_URI } from "../../src/auth/SocialSignIn";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

/** Kakao redirects here with ?code=...; the code is exchanged server-side. */
export default function KakaoCallbackScreen() {
  const { t } = useT();
  const { start } = useSession();
  const { code, error } = useLocalSearchParams<{ code?: string; error?: string }>();
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (!code || error) {
      setFailed(true);
      return;
    }
    signInWithKakao(code, KAKAO_REDIRECT_URI)
      .then((session) => {
        start(session);
        router.replace("/(shop)/(tabs)/profile" as never);
      })
      .catch(() => setFailed(true));
  }, [code, error, start]);

  return (
    <Screen>
      <Txt dim>{failed ? t("auth.error.GENERIC") : t("auth.social.kakao")}</Txt>
    </Screen>
  );
}
