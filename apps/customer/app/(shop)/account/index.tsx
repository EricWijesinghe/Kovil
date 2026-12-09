import { Button, Failed, Field, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { getMyProfile, type PersonalProfile } from "../../../src/account/accountApi";
import { PhoneChangeCard } from "../../../src/account/PhoneChangeCard";
import { displayPhone } from "../../../src/account/phone";
import { updateMyName } from "../../../src/api/commerce";
import { useT } from "../../../src/i18n";
import { latestMarketingConsent } from "../../../src/notifications/prefs";
import { useNotificationSettings } from "../../../src/notifications/useNotificationSettings";
import { useSession } from "../../../src/session/SessionProvider";

const NAME_MAX = 100;
type SaveStatus = "idle" | "saved" | "error" | "empty";

/** Personal info (C-73): view and edit name and phone, marketing consent. Leave-the-platform links go to C-74. */
export default function AccountScreen() {
  const { t } = useT();
  const { token, setName } = useSession();
  const notify = useNotificationSettings(token);
  const [profile, setProfile] = useState<PersonalProfile | null>(null);
  const [loadFailed, setLoadFailed] = useState(false);
  const [draft, setDraft] = useState("");
  const [changingPhone, setChangingPhone] = useState(false);
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState<SaveStatus>("idle");
  const [phoneNote, setPhoneNote] = useState<string | null>(null);

  const load = () => {
    if (!token) return;
    setLoadFailed(false);
    getMyProfile(token)
      .then((p) => { setProfile(p); setDraft(p.name); })
      .catch(() => setLoadFailed(true));
  };
  useEffect(load, [token]);

  if (!token) return null;
  if (loadFailed) {
    return (
      <Screen>
        <Txt variant="title">{t("mypage.account.title")}</Txt>
        <Failed text={t("mypage.account.loadFailed")} retryLabel={t("c.retry")} onRetry={load} />
      </Screen>
    );
  }
  if (!profile) return <Screen><Loading /></Screen>;

  const consent = notify.state.status === "ready" ? latestMarketingConsent(notify.state.consents) : undefined;
  const granted = !!consent && !consent.withdrawnAt;

  const save = () => {
    const next = draft.trim();
    if (!next) return setStatus("empty");
    setBusy(true);
    setStatus("idle");
    updateMyName(token, next)
      .then(() => { setName(next); setProfile({ ...profile, name: next }); setStatus("saved"); })
      .catch(() => setStatus("error"))
      .finally(() => setBusy(false));
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("mypage.account.title")}</Txt>
      <GlassCard>
        <Field
          label={t("mypage.account.name")}
          value={draft}
          onChangeText={(v) => { setDraft(v.slice(0, NAME_MAX)); setStatus("idle"); }}
          maxLength={NAME_MAX}
          accessibilityLabel={t("mypage.account.name")}
        />
        {status === "empty" ? <Txt variant="caption" tone={color.danger}>{t("mypage.account.nameRequired")}</Txt> : null}
        {status === "error" ? <Txt variant="caption" tone={color.danger}>{t("mypage.account.error")}</Txt> : null}
        {status === "saved" ? <Txt variant="caption" dim>{t("mypage.account.saved")}</Txt> : null}
      </GlassCard>
      <GlassCard>
        <Field label={t("mypage.account.email")} value={profile.email ?? ""} editable={false} accessibilityLabel={t("mypage.account.email")} />
        <Txt variant="caption" dim>{t(`mypage.account.signup.${profile.signupMethod}`)}</Txt>
        {changingPhone ? (
          <PhoneChangeCard
            token={token}
            onChanged={(p) => { setProfile(p); setChangingPhone(false); setPhoneNote(t("account.phone.changed")); }}
            onCancel={() => setChangingPhone(false)}
          />
        ) : (
          <>
            <Field label={t("mypage.account.phone")} value={displayPhone(profile.phone)} editable={false} accessibilityLabel={t("mypage.account.phone")} />
            <Button label={t("mypage.account.changePhone")} kind="glass" onPress={() => { setChangingPhone(true); setPhoneNote(null); }} />
          </>
        )}
        {phoneNote ? <Txt variant="caption" dim>{phoneNote}</Txt> : null}
      </GlassCard>
      <GlassCard>
        <Press
          onPress={() => notify.changeMarketing(!granted)}
          accessibilityRole="checkbox"
          accessibilityState={{ checked: granted, disabled: notify.state.status !== "ready" || notify.busy }}
          accessibilityLabel={t("mypage.account.marketing")}
        >
          <Ionicons name={granted ? "checkbox" : "square-outline"} size={22} color={color.text} />
          <Txt>{t("mypage.account.marketing")}</Txt>
        </Press>
      </GlassCard>
      <Button label={t("mypage.account.save")} busy={busy} disabled={draft.trim() === profile.name} onPress={save} />
      <GlassCard>
        <Button label={t("mypage.account.downloadData")} kind="glass" onPress={() => router.push("/(shop)/settings/privacy")} />
        <Button label={t("mypage.account.withdraw")} kind="danger" onPress={() => router.push("/(shop)/account/withdraw-blocked")} />
      </GlassCard>
    </Screen>
  );
}
