import { Button, Chip, color, Field, GlassCard, Press, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import type { Session } from "../api/types";
import { getSignInOptions, requestEmailOtp, requestPhoneOtp, signInWithIdToken, signInWithPassword, signUpWithPassword, verifyOtp, type SignInOptions } from "../api/auth";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { AgeBlock } from "./AgeBlock";
import { isPasswordFieldError, isTakenCode, takenAction, type TakenCode } from "./authErrors";
import { SocialSignIn } from "./SocialSignIn";
import { appleIdToken, googleIdToken } from "./providerTokens";
import { ForgotPassword } from "./ForgotPassword";
import { PasswordRules } from "./PasswordRules";
import { TermsChecklist } from "./TermsChecklist";
import { NO_TERMS, requiredAgreed, type TermsState } from "./termsAgreement";
import { isBirthDate, isEmail, isKrMobile, isOtpCode, isPassword, passwordsMatch, isSignupAgeAllowed, safeReturnTo } from "./validate";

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
  const [passwordConfirm, setPasswordConfirm] = useState("");
  const [birthDate, setBirthDate] = useState("");
  const [agreed, setAgreed] = useState<TermsState>(NO_TERMS);
  const [passwordError, setPasswordError] = useState<string | undefined>(undefined);
  const [taken, setTaken] = useState<TakenCode | undefined>(undefined);
  const clearErrors = () => {
    setError(undefined);
    setPasswordError(undefined);
    setTaken(undefined);
  };
  const [forgot, setForgot] = useState(false);
  const [phone, setPhone] = useState("");
  const [code, setCode] = useState("");
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);
  const [providers, setProviders] = useState<SignInOptions>({ kakaoClientId: null, googleClientId: null, appleClientId: null });

  // Dormant by default: a failed options call leaves Kakao hidden rather than blocking sign-in.
  useEffect(() => {
    if (intent !== "in") return;
    getSignInOptions().then(setProviders).catch(() => setProviders({ kakaoClientId: null, googleClientId: null, appleClientId: null }));
  }, [intent]);

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    clearErrors();
    try {
      await fn();
    } catch (e) {
      const code = e instanceof ApiError ? e.code : "GENERIC";
      if (isPasswordFieldError(code)) setPasswordError(t(`auth.error.${code}`));
      else if (isTakenCode(code)) setTaken(code);
      else setError(t(errorKey(e)));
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

  // A cancelled provider sheet returns no session and leaves the form as it was.
  const socialSignIn = (fn: () => Promise<Session | undefined>) => run(async () => {
    const session = await fn();
    if (!session) return;
    start(session);
    router.replace(safeReturnTo(returnTo) as never);
  });

  const signIn = (fn: () => Promise<Session>) => run(async () => {
    start(await fn());
    router.replace(safeReturnTo(returnTo) as never);
  });

  const submit = () => {
    if (method === "password") {
      if (intent === "up") {
        if (!isEmail(email) || !isPassword(password)) return setError(t("auth.error.PASSWORD_TOO_SHORT"));
        if (!passwordsMatch(password, passwordConfirm)) return setError(t("auth.error.PASSWORD_MISMATCH"));
        if (!isBirthDate(birthDate)) return setError(t("auth.error.AGE_RESTRICTED"));
        if (!requiredAgreed(agreed)) return setError(t("auth.error.CONSENT_REQUIRED"));
        return run(async () => {
          start(
            await signUpWithPassword({
              email,
              password,
              name: name.trim(),
              birthDate,
              consents: { terms: agreed.terms, privacy: agreed.privacy, marketing: agreed.marketing, termsVersion: TERMS_VERSION },
            }),
          );
          // C-09: the inbox comes before terms; the emailed link is what verifies the address.
          router.replace({ pathname: "/(auth)/verify-email", params: { email: email.trim(), returnTo: returnTo ?? "" } } as never);
        });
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
      {intent === "in" ? (
        <SocialSignIn
          googleClientId={providers.googleClientId}
          kakaoClientId={providers.kakaoClientId}
          appleClientId={providers.appleClientId}
          onGoogle={() => socialSignIn(async () => {
            const token = providers.googleClientId ? await googleIdToken(providers.googleClientId) : undefined;
            return token ? signInWithIdToken("google", token) : undefined;
          })}
          onApple={() => socialSignIn(async () => {
            const token = await appleIdToken();
            return token ? signInWithIdToken("apple", token) : undefined;
          })}
          onEmail={() => setMethod("password")}
        />
      ) : null}
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {(["password", "emailOtp", "phoneOtp"] as const).map((m) => (
          <Chip key={m} label={t(`auth.method.${m}`)} selected={method === m} onPress={() => { setMethod(m); setSent(false); clearErrors(); }} />
        ))}
      </View>
      {isPasswordUp ? <Field label={t("auth.name")} value={name} onChangeText={setName} autoComplete="name" /> : null}
      {method !== "phoneOtp" ? <Field label={t("auth.email")} value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" autoComplete="email" /> : null}
      {method === "password" ? <Field label={t("auth.password")} value={password} onChangeText={(v) => { setPassword(v); setPasswordError(undefined); }} secureTextEntry autoComplete="password" error={passwordError} /> : null}
      {taken ? <TakenCard code={taken} onKakao={() => router.replace("/(auth)/sign-in")} onEmailCode={() => { setMethod("emailOtp"); setSent(false); clearErrors(); }} /> : null}
      {isPasswordUp ? <PasswordRules password={password} /> : null}
      {isPasswordUp ? <Field label={t("auth.passwordConfirm")} value={passwordConfirm} onChangeText={setPasswordConfirm} secureTextEntry autoComplete="password" /> : null}
      {method === "password" && intent === "in" ? (
        <Press onPress={() => setForgot(true)} accessibilityRole="link">
          <Txt variant="caption" dim>{t("auth.forgot.link")}</Txt>
        </Press>
      ) : null}
      {isPasswordUp ? <Field label={t("auth.birthDate")} value={birthDate} onChangeText={setBirthDate} placeholder="YYYY-MM-DD" keyboardType="numbers-and-punctuation" /> : null}
      {isPasswordUp ? <TermsChecklist value={agreed} onChange={setAgreed} /> : null}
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

/** Existing account: offer only the login it was created with (C-10). */
function TakenCard({ code, onKakao, onEmailCode }: { code: TakenCode; onKakao: () => void; onEmailCode: () => void }) {
  const { t } = useT();
  const action = takenAction(code);
  return (
    <GlassCard style={{ padding: space.md, gap: space.sm }}>
      <Txt variant="body">{t("auth.taken.title")}</Txt>
      <Txt variant="caption" dim>{t(`auth.error.${code}`)}</Txt>
      {action === "kakao" ? (
        <Button kind="glass" label={t("auth.taken.kakao")} onPress={onKakao} />
      ) : (
        <Button kind="glass" label={t("auth.taken.emailCode")} onPress={onEmailCode} />
      )}
    </GlassCard>
  );
}

function errorKey(e: unknown): string {
  return e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC";
}
