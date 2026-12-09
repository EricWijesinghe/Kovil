import { Button, Chip, color, Field, GlassCard, Press, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import type { Session } from "../api/types";
import { getSignInOptions, requestEmailOtp, requestPhoneOtp, signInWithPassword, signUpWithPassword, verifyOtp } from "../api/auth";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { AgeBlock } from "./AgeBlock";
import { SocialSignIn } from "./SocialSignIn";
import { ForgotPassword } from "./ForgotPassword";
import { PasswordRules } from "./PasswordRules";
import { TermsDoc } from "./TermsDoc";
import { isBirthDate, isEmail, isKrMobile, isOtpCode, isPassword, isSignupAgeAllowed, safeReturnTo } from "./validate";

type Method = "password" | "emailOtp" | "phoneOtp";
type Intent = "in" | "up";

/** One form for sign-in and sign-up. Foreigners use email OTP; KR numbers use phone OTP (ADR-011). */
export function AuthForm({ intent, returnTo }: { intent: Intent; returnTo?: string | undefined }) {
  const { t } = useT();
  const { start } = useSession();
  const [method, setMethod] = useState<Method>("password");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [birthDate, setBirthDate] = useState("");
  const [terms, setTerms] = useState(false);
  const [privacy, setPrivacy] = useState(false);
  const [marketing, setMarketing] = useState(false);
  const [viewTerms, setViewTerms] = useState(false);
  const [forgot, setForgot] = useState(false);
  const [phone, setPhone] = useState("");
  const [code, setCode] = useState("");
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);
  const [kakaoClientId, setKakaoClientId] = useState<string | null>(null);

  // Dormant by default: a failed options call leaves Kakao hidden rather than blocking sign-in.
  useEffect(() => {
    if (intent !== "in") return;
    getSignInOptions().then((o) => setKakaoClientId(o.kakaoClientId)).catch(() => setKakaoClientId(null));
  }, [intent]);

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    setError(undefined);
    try {
      await fn();
    } catch (e) {
      setError(t(errorKey(e)));
    } finally {
      setBusy(false);
    }
  };

  const sendCode = () => run(async () => {
    if (method === "emailOtp") {
      if (!isEmail(email)) throw new ApiError(422, "EMAIL_INVALID");
      await requestEmailOtp(email);
    } else {
      if (!isKrMobile(phone)) throw new ApiError(422, "PHONE_INVALID");
      await requestPhoneOtp(phone);
    }
    setSent(true);
  });

  const signIn = (fn: () => Promise<Session>) => run(async () => {
    start(await fn());
    router.replace(safeReturnTo(returnTo) as never);
  });

  const submit = () => {
    if (method === "password") {
      if (intent === "up") {
        if (!isEmail(email) || !isPassword(password)) return setError(t("auth.error.PASSWORD_TOO_SHORT"));
        if (!isBirthDate(birthDate)) return setError(t("auth.error.AGE_RESTRICTED"));
        if (!terms || !privacy) return setError(t("auth.error.CONSENT_REQUIRED"));
        return signIn(() =>
          signUpWithPassword({
            email,
            password,
            name: name.trim(),
            birthDate,
            consents: { terms, privacy, marketing, termsVersion: TERMS_VERSION },
          }),
        );
      }
      // Sign-in only checks presence: older accounts must not be locked out by a later length rule.
      if (!isEmail(email) || password.length === 0) return setError(t("auth.error.CREDENTIALS_INVALID"));
      return signIn(() => signInWithPassword(email, password));
    }
    if (!isOtpCode(code)) {
      setError(t("auth.error.CODE_INVALID"));
      return;
    }
    return signIn(() => verifyOtp(method === "emailOtp" ? { email } : { phone: phone.replace(/[\s-]/g, "") }, code.trim()));
  };

  if (intent === "up" && isBirthDate(birthDate) && !isSignupAgeAllowed(birthDate)) return <AgeBlock />;
  if (forgot) return <ForgotPassword initialEmail={email} onBack={() => setForgot(false)} />;

  const title = intent === "up" ? t("auth.signUp") : t("auth.signIn");
  const isPasswordUp = intent === "up" && method === "password";
  return (
    <GlassCard strong style={{ padding: space.xl }}>
      <Txt variant="title">{title}</Txt>
      {intent === "in" ? <SocialSignIn kakaoClientId={kakaoClientId} onEmail={() => setMethod("password")} /> : null}
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {(["password", "emailOtp", "phoneOtp"] as const).map((m) => (
          <Chip key={m} label={t(`auth.method.${m}`)} selected={method === m} onPress={() => { setMethod(m); setSent(false); setError(undefined); }} />
        ))}
      </View>
      {isPasswordUp ? <Field label={t("auth.name")} value={name} onChangeText={setName} autoComplete="name" /> : null}
      {method !== "phoneOtp" ? <Field label={t("auth.email")} value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" autoComplete="email" /> : null}
      {method === "password" ? <Field label={t("auth.password")} value={password} onChangeText={setPassword} secureTextEntry autoComplete="password" /> : null}
      {isPasswordUp ? <PasswordRules password={password} /> : null}
      {method === "password" && intent === "in" ? (
        <Press onPress={() => setForgot(true)} accessibilityRole="link">
          <Txt variant="caption" dim>{t("auth.forgot.link")}</Txt>
        </Press>
      ) : null}
      {isPasswordUp ? <Field label={t("auth.birthDate")} value={birthDate} onChangeText={setBirthDate} placeholder="YYYY-MM-DD" keyboardType="numbers-and-punctuation" /> : null}
      {isPasswordUp ? (
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          <Chip label={t("auth.consent.required")} selected={terms && privacy} onPress={() => { const next = !(terms && privacy); setTerms(next); setPrivacy(next); }} />
          <Chip label={t("auth.consent.marketing")} selected={marketing} onPress={() => setMarketing(!marketing)} />
          <Press onPress={() => setViewTerms(!viewTerms)} accessibilityRole="button">
            <Txt variant="caption" tone={color.brand.text}>{t("auth.terms.view")}</Txt>
          </Press>
        </View>
      ) : null}
      {isPasswordUp && viewTerms ? <TermsDoc title={t("auth.terms.title")} /> : null}
      {method === "phoneOtp" ? <Field label={t("auth.phone")} value={phone} onChangeText={setPhone} keyboardType="phone-pad" autoComplete="tel" /> : null}
      {method !== "password" && sent ? <Field label={t("auth.code")} value={code} onChangeText={setCode} keyboardType="number-pad" maxLength={6} /> : null}
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
      {method === "password" ? (
        <Button label={title} onPress={submit} busy={busy} />
      ) : sent ? (
        <Button label={t("auth.verify")} onPress={submit} busy={busy} />
      ) : (
        <Button label={t("auth.sendCode")} onPress={sendCode} busy={busy} />
      )}
    </GlassCard>
  );
}

/** Must match SignUpPolicy.TERMS_VERSION on the server. */
const TERMS_VERSION = "v1";

function errorKey(e: unknown): string {
  return e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC";
}
