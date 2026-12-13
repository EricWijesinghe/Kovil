import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";
import { color, space, Txt } from "@kovil/ui";
import { Redirect } from "expo-router";
import { useState } from "react";
import { KeyboardAvoidingView, Platform, ScrollView, View } from "react-native";
import { ApiError, errorKey } from "../src/api/errors";
import { useSession } from "../src/auth/SessionProvider";
import { NOT_STAFF } from "../src/auth/signIn";
import { BrandLogo } from "../src/config/BrandLogo";
import { useT, type MessageKey } from "../src/i18n";
import { Input } from "../src/ui/Input";
import { AButton } from "../src/ui/Kit";
import { admin } from "../src/ui/palette";

type Step = { kind: "email" } | { kind: "totp"; challengeId: string } | { kind: "passkeyOnly" };
const CODE = /^\d{6}$/;

/** Staff codes to copy; server detail is never shown (it could echo input). */
function signInError(e: unknown): MessageKey {
  if (e === NOT_STAFF) return "auth.notStaff";
  if (e instanceof ApiError && e.code === "TURNSTILE_FAILED") return "auth.turnstileFailed";
  if (e instanceof ApiError && (e.code === "INVALID_CREDENTIALS" || e.status === 401))
    return "auth.invalidCode";
  return errorKey(e);
}

/** a-login on mobile: email, Turnstile, then TOTP (every admin uses two-step verification, A-01). */
export default function SignIn() {
  const { t } = useT();
  const session = useSession();
  const [step, setStep] = useState<Step>({ kind: "email" });
  const [email, setEmail] = useState("");
  const [code, setCode] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<MessageKey | null>(null);

  if (session.state.kind === "signedIn") return <Redirect href="/" />;

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    setError(null);
    try {
      await fn();
    } catch (e) {
      setError(signInError(e));
    } finally {
      setBusy(false);
    }
  };
  const next = () => run(async () => setStep(await session.start(email)));
  const verify = (challengeId: string) =>
    run(async () => {
      const value = code;
      setCode("");
      await session.finish(challengeId, value);
    });
  const back = () => {
    setStep({ kind: "email" });
    setError(null);
  };

  return (
    <KeyboardAvoidingView
      behavior={Platform.OS === "ios" ? "padding" : undefined}
      style={{ flex: 1, backgroundColor: color.light.bg }}
    >
      <ScrollView
        keyboardShouldPersistTaps="handled"
        contentContainerStyle={{ flexGrow: 1, justifyContent: "center", padding: space.xl, gap: space.lg }}
      >
        <View style={{ alignItems: "center", gap: space.md }}>
          <BrandLogo width={140} />
          <View
            style={{ backgroundColor: admin.chip, borderRadius: 4, paddingHorizontal: 7, paddingVertical: 2 }}
          >
            <Txt variant="caption" tone={admin.barText} style={{ fontWeight: "800", fontSize: 11 }}>
              {t("app.adminChip")}
            </Txt>
          </View>
        </View>
        <View
          style={{
            backgroundColor: color.light.bg,
            borderWidth: 1,
            borderColor: color.line,
            borderRadius: 12,
            padding: space.xl,
            gap: space.md,
          }}
        >
          {step.kind === "email" ? (
            <>
              <Txt variant="headline" accessibilityRole="header">
                {t("auth.title")}
              </Txt>
              <Input
                testID="sign-in-email"
                label={t("auth.email")}
                placeholder={t("auth.emailPlaceholder")}
                value={email}
                onChangeText={setEmail}
                autoCapitalize="none"
                autoCorrect={false}
                keyboardType="email-address"
                textContentType="username"
                autoComplete="email"
              />
              <AButton
                testID="sign-in-next"
                label={t("auth.next")}
                busy={busy}
                disabled={!email.includes("@")}
                onPress={() => void next()}
              />
            </>
          ) : step.kind === "totp" ? (
            <>
              <Txt variant="headline" accessibilityRole="header">
                {t("auth.totpTitle")}
              </Txt>
              <Txt dim>{t("auth.totpHint")}</Txt>
              <Input
                testID="sign-in-code"
                label={t("auth.totp")}
                value={code}
                onChangeText={setCode}
                keyboardType="number-pad"
                textContentType="oneTimeCode"
                autoComplete="one-time-code"
                maxLength={6}
              />
              <AButton
                testID="sign-in-verify"
                label={t("auth.verify")}
                busy={busy}
                disabled={!CODE.test(code.trim())}
                onPress={() => void verify(step.challengeId)}
              />
              <AButton kind="o" label={t("auth.back")} onPress={back} />
            </>
          ) : (
            <>
              <Txt>{t("auth.passkeyOnly")}</Txt>
              <AButton kind="o" label={t("auth.back")} onPress={back} />
            </>
          )}
          {error ? (
            <Txt variant="caption" tone={admin.red} accessibilityRole="alert">
              {t(error)}
            </Txt>
          ) : null}
          <Txt variant="caption" dim>
            {t("auth.audit")}
          </Txt>
        </View>
        <Txt variant="caption" dim style={{ textAlign: "center" }}>
          {COPYRIGHT_NOTICE}
        </Txt>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}
