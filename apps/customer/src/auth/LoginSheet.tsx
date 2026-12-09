import { GlassSheet, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { getSignInOptions } from "../api/auth";
import { useT } from "../i18n";
import { SocialSignIn } from "./SocialSignIn";

/** c-login-sheet: guest gate for like, save, comment and write. Same four options as the sign-in screen, in place. */
export function LoginSheet({ visible, onClose }: { visible: boolean; onClose: () => void }) {
  const { t } = useT();
  const [kakaoClientId, setKakaoClientId] = useState<string | null>(null);
  useEffect(() => {
    if (!visible) return;
    getSignInOptions().then((o) => setKakaoClientId(o.kakaoClientId)).catch(() => setKakaoClientId(null));
  }, [visible]);
  const useEmail = () => {
    onClose();
    router.push("/(auth)/sign-in");
  };
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={{ gap: space.md }}>
        <Txt variant="title">{t("auth.sheet.title")}</Txt>
        <SocialSignIn kakaoClientId={kakaoClientId} onEmail={useEmail} />
      </View>
    </GlassSheet>
  );
}
