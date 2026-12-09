import { Button, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { Linking, View } from "react-native";
import { useT } from "../i18n";
import { appleAvailable } from "./providerTokens";

/** Kakao callback route; must match the redirect URI registered in Kakao Developers. */
export const KAKAO_REDIRECT_URI = "kovil://auth/kakao";

export interface SocialSignInProps {
  googleClientId: string | null;
  kakaoClientId: string | null;
  appleClientId: string | null;
  onGoogle: () => void;
  onApple: () => void;
  onEmail: () => void;
}

/**
 * Order is fixed by the spec: Google, Kakao, Apple, Email. Each provider shows only when configured
 * (backend sign-in options); Apple also needs the native iOS capability. Nothing is shown as "not available".
 */
export function SocialSignIn({ googleClientId, kakaoClientId, appleClientId, onGoogle, onApple, onEmail }: SocialSignInProps) {
  const { t } = useT();
  const [appleReady, setAppleReady] = useState(false);
  useEffect(() => {
    if (!appleClientId) return;
    void appleAvailable().then(setAppleReady).catch(() => setAppleReady(false));
  }, [appleClientId]);
  const openKakao = () => {
    if (!kakaoClientId) return;
    const query = `client_id=${encodeURIComponent(kakaoClientId)}&redirect_uri=${encodeURIComponent(KAKAO_REDIRECT_URI)}&response_type=code`;
    void Linking.openURL(`https://kauth.kakao.com/oauth/authorize?${query}`);
  };
  return (
    <View style={{ gap: space.sm }}>
      {googleClientId ? <Button label={t("auth.social.google")} kind="glass" onPress={onGoogle} /> : null}
      {kakaoClientId ? <Button label={t("auth.social.kakao")} kind="glass" onPress={openKakao} /> : null}
      {appleClientId && appleReady ? <Button label={t("auth.social.apple")} kind="glass" onPress={onApple} /> : null}
      <Button label={t("auth.social.email")} kind="glass" onPress={onEmail} />
    </View>
  );
}
