import { Button, space } from "@kovil/ui";
import { Linking, View } from "react-native";
import { useT } from "../i18n";

/** Kakao callback route; must match the redirect URI registered in Kakao Developers. */
export const KAKAO_REDIRECT_URI = "kovil://auth/kakao";

/**
 * Spec order: Google, Kakao, Apple, Email. A provider shows only when the backend reports it configured;
 * Google and Apple have no client flow in the app yet, so they stay hidden rather than showing dead buttons.
 */
export function SocialSignIn({ kakaoClientId, onEmail }: { kakaoClientId: string | null; onEmail: () => void }) {
  const { t } = useT();
  const openKakao = () => {
    if (!kakaoClientId) return;
    const query = `client_id=${encodeURIComponent(kakaoClientId)}&redirect_uri=${encodeURIComponent(KAKAO_REDIRECT_URI)}&response_type=code`;
    void Linking.openURL(`https://kauth.kakao.com/oauth/authorize?${query}`);
  };
  return (
    <View style={{ gap: space.sm }}>
      {kakaoClientId ? <Button label={t("auth.social.kakao")} kind="glass" onPress={openKakao} /> : null}
      <Button label={t("auth.social.email")} kind="glass" onPress={onEmail} />
    </View>
  );
}
