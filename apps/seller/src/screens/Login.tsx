import { useState, type FormEvent } from "react";
import { useNavigate } from "@tanstack/react-router";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { Logo } from "../ui/Logo";

export function LoginScreen() {
  const { t } = useT();
  const { signIn } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const onSubmit = async (event: FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await signIn(email, password);
      await navigate({ to: "/" });
    } catch (caught) {
      setError(caught instanceof Error && caught.message === "NOT_SELLER" ? t("login.notSeller") : t("login.error"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-white p-8">
      <form onSubmit={onSubmit} className="flex w-[360px] flex-col gap-4">
        <Logo />
        <h1 className="text-xl font-bold">{t("login.title")}</h1>
        <label className="flex flex-col gap-1 text-sm">
          {t("login.email")}
          <input className="h-10 rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm" type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </label>
        <label className="flex flex-col gap-1 text-sm">
          {t("login.password")}
          <input className="h-10 rounded-[10px] border border-[#dddddd] bg-canvas px-3 text-sm" type="password" autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </label>
        {error !== null && (
          <p role="alert" className="text-sm text-red-600">
            {error}
          </p>
        )}
        <Button type="submit" variant="primary" size="block" disabled={busy}>
          {t("login.submit")}
        </Button>
      </form>
    </div>
  );
}
