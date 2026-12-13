import { Button, space } from "@kovil/ui";
import * as Google from "expo-auth-session/providers/google";
import { useEffect, useRef, useState } from "react";
import { Linking, View } from "react-native";
import type { SignInOptions } from "../api/auth";
import { useT } from "../i18n";
import { kakaoAuthorizeUrl } from "./loginGateRules";
import { appleAvailable, googleClientIdFor } from "./providerTokens";

/** Only configured platform clients are passed; the provider picks the one for the running platform. */
function googleRequestConfig(o: SignInOptions): Parameters<typeof Google.useIdTokenAuthRequest>[0] {
  return {
    ...(o.googleIosClientId ? { iosClientId: o.googleIosClientId } : {}),
    ...(o.googleAndroidClientId ? { androidClientId: o.googleAndroidClientId } : {}),
    ...(o.googleWebClientId ? { webClientId: o.googleWebClientId } : {}),
  };
}

/**
 * Mounted only when a Google client is configured: the provider hook throws on web without webClientId,
 * which would blank the whole sign-in screen.
 */
function GoogleButton({ providers, onGoogleToken }: Pick<SocialSignInProps, "providers" | "onGoogleToken">) {
  const { t } = useT();
  const [, googleResponse, promptGoogle] = Google.useIdTokenAuthRequest(googleRequestConfig(providers));
  // Each Google result is handled once, even though the callback identity changes every render.
  const handled = useRef<unknown>(null);
  useEffect(() => {
    if (!googleResponse || googleResponse === handled.current) return;
    handled.current = googleResponse;
    if (googleResponse.type === "success" && googleResponse.params.id_token) onGoogleToken(googleResponse.params.id_token);
  }, [googleResponse, onGoogleToken]);
  return <Button label={t("loginGate.provider.google")} kind="glass" onPress={() => void promptGoogle()} />;
}

/** Kakao callback route; must match the redirect URI registered in Kakao Developers. */
export const KAKAO_REDIRECT_URI = "kovil://auth/kakao";

export interface SocialSignInProps {
  providers: SignInOptions;
  /** Google ID token from the platform OAuth client; the backend verifies its audience. */
  onGoogleToken: (idToken: string) => void;
  onApple: () => void;
  onEmail: () => void;
  /** Carried through Kakao's OAuth `state` so the callback returns the guest to their screen. */
  returnTo?: string | undefined;
}

/**
 * Order is fixed by the spec: Google, Kakao, Apple, Email. Each provider shows only when configured
 * (backend sign-in options); Apple also needs the native iOS capability. Nothing is shown as "not available".
 */
export function SocialSignIn({ providers, onGoogleToken, onApple, onEmail, returnTo }: SocialSignInProps) {
  const { t } = useT();
  const googleClientId = googleClientIdFor(providers);
  const [appleReady, setAppleReady] = useState(false);
  useEffect(() => {
    if (!providers.appleClientId) return;
    void appleAvailable().then(setAppleReady).catch(() => setAppleReady(false));
  }, [providers.appleClientId]);
  const openKakao = () => {
    if (!providers.kakaoClientId) return;
    void Linking.openURL(kakaoAuthorizeUrl(providers.kakaoClientId, KAKAO_REDIRECT_URI, returnTo));
  };
  return (
    <View style={{ gap: space.sm }}>
      {googleClientId ? <GoogleButton providers={providers} onGoogleToken={onGoogleToken} /> : null}
      {providers.kakaoClientId ? <Button label={t("loginGate.provider.kakao")} kind="glass" onPress={openKakao} /> : null}
      {providers.appleClientId && appleReady ? <Button label={t("loginGate.provider.apple")} kind="glass" onPress={onApple} /> : null}
      <Button label={t("loginGate.provider.email")} kind="glass" onPress={onEmail} />
    </View>
  );
}
