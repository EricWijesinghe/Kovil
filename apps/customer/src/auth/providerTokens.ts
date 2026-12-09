import * as AppleAuthentication from "expo-apple-authentication";
import * as AuthSession from "expo-auth-session";
import * as Crypto from "expo-crypto";
import { Platform } from "react-native";

// Google OpenID endpoints; the ID token (not an access token) is what the backend verifies.
const GOOGLE_DISCOVERY: AuthSession.DiscoveryDocument = {
  authorizationEndpoint: "https://accounts.google.com/o/oauth2/v2/auth",
};

/** Returns the Google ID token, or undefined when the user cancels. The nonce binds the token to this request. */
export async function googleIdToken(clientId: string): Promise<string | undefined> {
  const request = new AuthSession.AuthRequest({
    clientId,
    redirectUri: AuthSession.makeRedirectUri({ scheme: "kovil", path: "auth/google" }),
    responseType: AuthSession.ResponseType.IdToken,
    scopes: ["openid", "email", "profile"],
    extraParams: { nonce: Crypto.randomUUID() },
  });
  const result = await request.promptAsync(GOOGLE_DISCOVERY);
  if (result.type !== "success") return undefined;
  return result.params.id_token;
}

/** Sign in with Apple is native-only on iOS (App Store guideline 4.8). */
export async function appleAvailable(): Promise<boolean> {
  return Platform.OS === "ios" && (await AppleAuthentication.isAvailableAsync());
}

/** Returns the Apple identity token, or undefined when the user cancels. */
export async function appleIdToken(): Promise<string | undefined> {
  try {
    const credential = await AppleAuthentication.signInAsync({
      requestedScopes: [AppleAuthentication.AppleAuthenticationScope.FULL_NAME, AppleAuthentication.AppleAuthenticationScope.EMAIL],
    });
    return credential.identityToken ?? undefined;
  } catch (e) {
    if ((e as { code?: string }).code === "ERR_REQUEST_CANCELED") return undefined;
    throw e;
  }
}
