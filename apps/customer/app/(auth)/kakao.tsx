import { Screen, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { signInWithKakao } from "../../src/api/auth";
import { kakaoReturnTo } from "../../src/auth/loginGateRules";
import { KAKAO_REDIRECT_URI } from "../../src/auth/SocialSignIn";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

/** Kakao redirects here with ?code=...&state=<returnTo>; the code is exchanged server-side. */
export default function KakaoCallbackScreen() {
  const { t } = useT();
  const { start } = useSession();
  const { code, error, state } = useLocalSearchParams<{ code?: string; error?: string; state?: string }>();
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    if (!code || error) {
      setFailed(true);
      return;
    }
    signInWithKakao(code, KAKAO_REDIRECT_URI)
      .then((session) => {
        start(session);
        router.replace(kakaoReturnTo(state) as never);
      })
      .catch(() => setFailed(true));
  }, [code, error, state, start]);

  return (
    <Screen>
      <Txt dim>{failed ? t("auth.error.GENERIC") : t("auth.social.kakao")}</Txt>
    </Screen>
  );
}
