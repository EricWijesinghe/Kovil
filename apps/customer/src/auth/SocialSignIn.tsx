import { Button, space } from "@kovil/ui";
import { Linking, View } from "react-native";
import { useT } from "../i18n";

/** Kakao callback route; must match the redirect URI registered in Kakao Developers. */
export const KAKAO_REDIRECT_URI = "kovil://auth/kakao";

/** Order is fixed by the spec: Google, Kakao, Apple, Email. */
export function SocialSignIn({ kakaoClientId, onEmail }: { kakaoClientId: string | null; onEmail: () => void }) {
  const { t } = useT();
  const soon = t("auth.social.notAvailable");
  const openKakao = () => {
    if (!kakaoClientId) return;
    const query = `client_id=${encodeURIComponent(kakaoClientId)}&redirect_uri=${encodeURIComponent(KAKAO_REDIRECT_URI)}&response_type=code`;
    void Linking.openURL(`https://kauth.kakao.com/oauth/authorize?${query}`);
  };
  return (
    <View style={{ gap: space.sm }}>
      <Button label={`${t("auth.social.google")} · ${soon}`} kind="glass" disabled onPress={undefined} />
      {kakaoClientId ? (
        <Button label={t("auth.social.kakao")} kind="glass" onPress={openKakao} />
      ) : (
        <Button label={`${t("auth.social.kakao")} · ${soon}`} kind="glass" disabled onPress={undefined} />
      )}
      <Button label={`${t("auth.social.apple")} · ${soon}`} kind="glass" disabled onPress={undefined} />
      <Button label={t("auth.social.email")} kind="glass" onPress={onEmail} />
    </View>
  );
}
