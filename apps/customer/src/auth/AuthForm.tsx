import { Button, Chip, color, Field, GlassCard, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { ApiError } from "../api/client";
import type { Session } from "../api/types";
import { requestEmailOtp, requestPhoneOtp, signInWithPassword, signUpWithPassword, verifyOtp } from "../api/auth";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { isEmail, isKrMobile, isOtpCode, isPassword } from "./validate";

type Method = "password" | "emailOtp" | "phoneOtp";
type Intent = "in" | "up";

/** One form for sign-in and sign-up. Foreigners use email OTP; KR numbers use phone OTP (ADR-011). */
export function AuthForm({ intent }: { intent: Intent }) {
  const { t } = useT();
  const { start } = useSession();
  const [method, setMethod] = useState<Method>("password");
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [phone, setPhone] = useState("");
  const [code, setCode] = useState("");
  const [sent, setSent] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | undefined>(undefined);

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
    router.replace("/(shop)/(tabs)/profile");
  });

  const submit = () => {
    if (method === "password") {
      if (!isEmail(email) || !isPassword(password)) {
        setError(t("auth.error.CREDENTIALS_INVALID"));
        return;
      }
      return signIn(() => (intent === "up" ? signUpWithPassword({ email, password, name: name.trim() }) : signInWithPassword(email, password)));
    }
    if (!isOtpCode(code)) {
      setError(t("auth.error.CODE_INVALID"));
      return;
    }
    return signIn(() => verifyOtp(method === "emailOtp" ? { email } : { phone: phone.replace(/[\s-]/g, "") }, code.trim()));
  };

  const title = intent === "up" ? t("auth.signUp") : t("auth.signIn");
  return (
    <GlassCard strong style={{ padding: space.xl }}>
      <Txt variant="title">{title}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {(["password", "emailOtp", "phoneOtp"] as const).map((m) => (
          <Chip key={m} label={t(`auth.method.${m}`)} selected={method === m} onPress={() => { setMethod(m); setSent(false); setError(undefined); }} />
        ))}
      </View>
      {intent === "up" && method === "password" ? <Field label={t("auth.name")} value={name} onChangeText={setName} autoComplete="name" /> : null}
      {method !== "phoneOtp" ? <Field label={t("auth.email")} value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" autoComplete="email" /> : null}
      {method === "password" ? <Field label={t("auth.password")} value={password} onChangeText={setPassword} secureTextEntry autoComplete="password" /> : null}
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

function errorKey(e: unknown): string {
  return e instanceof ApiError ? `auth.error.${e.code}` : "auth.error.GENERIC";
}
