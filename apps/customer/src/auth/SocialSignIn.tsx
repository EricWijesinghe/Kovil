import { Button, space } from "@kovil/ui";
import * as Google from "expo-auth-session/providers/google";
import { useEffect, useRef, useState } from "react";
import { Linking, View } from "react-native";
import type { SignInOptions } from "../api/auth";
import { useT } from "../i18n";
import { appleAvailable, googleClientIdFor } from "./providerTokens";

/**
 * The Google hook throws when the running platform has no client id, so it lives in a child that only
 * mounts when that client is configured (sign-in options return null for unset platforms).
 */
function GoogleButton({ providers, onToken }: { providers: SignInOptions; onToken: (idToken: string) => void }) {
  const { t } = useT();
  const [, response, promptGoogle] = Google.useIdTokenAuthRequest(googleRequestConfig(providers));
  // Each Google result is handled once, even though the callback identity changes every render.
  const handled = useRef<unknown>(null);
  useEffect(() => {
    if (!response || response === handled.current) return;
    handled.current = response;
    if (response.type === "success" && response.params.id_token) onToken(response.params.id_token);
  }, [response, onToken]);
  return <Button label={t("auth.social.google")} kind="glass" onPress={() => void promptGoogle()} />;
}

/** Only configured platform clients are passed; the provider picks the one for the running platform. */
function googleRequestConfig(o: SignInOptions): Parameters<typeof Google.useIdTokenAuthRequest>[0] {
  return {
    ...(o.googleIosClientId ? { iosClientId: o.googleIosClientId } : {}),
    ...(o.googleAndroidClientId ? { androidClientId: o.googleAndroidClientId } : {}),
    ...(o.googleWebClientId ? { webClientId: o.googleWebClientId } : {}),
  };
}

/** Kakao callback route; must match the redirect URI registered in Kakao Developers. */
export const KAKAO_REDIRECT_URI = "kovil://auth/kakao";

export interface SocialSignInProps {
  providers: SignInOptions;
  /** Google ID token from the platform OAuth client; the backend verifies its audience. */
  onGoogleToken: (idToken: string) => void;
  onApple: () => void;
  onEmail: () => void;
}

/**
 * Order is fixed by the spec: Google, Kakao, Apple, Email. Each provider shows only when configured
 * (backend sign-in options); Apple also needs the native iOS capability. Nothing is shown as "not available".
 */
export function SocialSignIn({ providers, onGoogleToken, onApple, onEmail }: SocialSignInProps) {
  const { t } = useT();
  const googleClientId = googleClientIdFor(providers);
  const [appleReady, setAppleReady] = useState(false);
  useEffect(() => {
    if (!providers.appleClientId) return;
    void appleAvailable().then(setAppleReady).catch(() => setAppleReady(false));
  }, [providers.appleClientId]);
  const openKakao = () => {
    if (!providers.kakaoClientId) return;
    const query = `client_id=${encodeURIComponent(providers.kakaoClientId)}&redirect_uri=${encodeURIComponent(KAKAO_REDIRECT_URI)}&response_type=code`;
    void Linking.openURL(`https://kauth.kakao.com/oauth/authorize?${query}`);
  };
  return (
    <View style={{ gap: space.sm }}>
      {googleClientId ? <GoogleButton providers={providers} onToken={onGoogleToken} /> : null}
      {providers.kakaoClientId ? <Button label={t("auth.social.kakao")} kind="glass" onPress={openKakao} /> : null}
      {providers.appleClientId && appleReady ? <Button label={t("auth.social.apple")} kind="glass" onPress={onApple} /> : null}
      <Button label={t("auth.social.email")} kind="glass" onPress={onEmail} />
    </View>
  );
}
