import * as AppleAuthentication from "expo-apple-authentication";
import { Platform } from "react-native";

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

/** The Google OAuth client for this platform, or null when it is not configured. */
export function googleClientIdFor(options: { googleIosClientId: string | null; googleAndroidClientId: string | null; googleWebClientId: string | null }): string | null {
  if (Platform.OS === "ios") return options.googleIosClientId;
  if (Platform.OS === "android") return options.googleAndroidClientId;
  return options.googleWebClientId;
}
