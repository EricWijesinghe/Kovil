import { color, GlassSheet, Icon, Press, radius, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { ApiError } from "../api/client";
import type { Session } from "../api/types";
import { getSignInOptions, NO_PROVIDERS, signInWithIdToken, type SignInOptions } from "../api/auth";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { appleIdToken } from "./providerTokens";
import { authHref } from "./signInHref";
import { SocialSignIn } from "./SocialSignIn";

export interface LoginSheetProps {
  visible: boolean;
  onClose: () => void;
  /** Same-app path the guest returns to after signing up or logging in (C-04). */
  returnTo?: string | undefined;
  /** Runs after an in-sheet social sign-in, so the guest's action continues on the same screen. */
  onSignedIn?: (() => void) | undefined;
}

/**
 * Guest login sheet (prototype c-login-sheet, DF P1-7): "Sign up to continue", the 20% offer, providers in the
 * order Google, Kakao, Apple, Email (unconfigured social providers stay hidden), then "Already have an account? Log in".
 */
export function LoginSheet({ visible, onClose, returnTo, onSignedIn }: LoginSheetProps) {
  const { t } = useT();
  const { start } = useSession();
  const [providers, setProviders] = useState<SignInOptions>(NO_PROVIDERS);
  const [error, setError] = useState<string | undefined>(undefined);

  // Dormant by default: a failed options call leaves social buttons hidden; email always works.
  useEffect(() => {
    if (!visible) return;
    setError(undefined);
    getSignInOptions().then(setProviders).catch(() => setProviders(NO_PROVIDERS));
  }, [visible]);

  const social = async (fn: () => Promise<Session | undefined>) => {
    setError(undefined);
    try {
      const session = await fn();
      if (!session) return;
      start(session);
      onClose();
      onSignedIn?.();
    } catch (e) {
      setError(t(e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC"));
    }
  };

  const go = (screen: "sign-in" | "sign-up") => {
    onClose();
    router.push(authHref(screen, returnTo) as never);
  };

  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.sheet}>
        <Txt variant="title" accessibilityRole="header">{t("loginGate.title")}</Txt>
        <View style={styles.offer}>
          <Icon name="ticket" size={20} color={color.text} />
          <Txt variant="body" style={styles.offerText}>{t("loginGate.offer")}</Txt>
        </View>
        <SocialSignIn
          providers={providers}
          returnTo={returnTo}
          onGoogleToken={(token) => void social(() => signInWithIdToken("google", token))}
          onApple={() => void social(async () => {
            const token = await appleIdToken();
            return token ? signInWithIdToken("apple", token) : undefined;
          })}
          onEmail={() => go("sign-up")}
        />
        {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
        <Press onPress={() => go("sign-in")} accessibilityRole="link" style={styles.login}>
          <Txt variant="caption" dim>
            {t("loginGate.haveAccount")} <Txt variant="caption" style={styles.underline}>{t("loginGate.logIn")}</Txt>
          </Txt>
        </Press>
      </View>
    </GlassSheet>
  );
}

const styles = StyleSheet.create({
  sheet: { gap: space.md, padding: space.lg },
  offer: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.sm,
    padding: space.md,
    borderRadius: radius.md,
    borderWidth: StyleSheet.hairlineWidth,
    borderColor: color.line,
  },
  offerText: { flex: 1 },
  login: { alignSelf: "center", paddingVertical: space.sm },
  underline: { textDecorationLine: "underline" },
});
