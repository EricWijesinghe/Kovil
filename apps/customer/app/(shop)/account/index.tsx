import { Button, Field, GlassCard, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { ScrollView } from "react-native";
import { getMe, setMyNationality, updateMyName } from "../../../src/api/commerce";
import { NATIONALITY_CODES, nationalityLabel } from "../../../src/account/nationality";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

const NAME_MAX = 100;

/** Account: edit display name, then links to addresses, privacy centre and leaving the platform. */
export default function AccountScreen() {
  const { t, locale } = useT();
  const { token, me, setName, setNationality } = useSession();
  const [nationality, setNationalityState] = useState<string | null>(me?.nationality ?? null);
  const [pickerOpen, setPickerOpen] = useState(false);
  const [natBusy, setNatBusy] = useState(false);
  const [draft, setDraft] = useState(me?.name ?? "");
  const [busy, setBusy] = useState(false);
  const [status, setStatus] = useState<"idle" | "saved" | "error" | "empty">("idle");

  const save = () => {
    const next = draft.trim();
    if (!token) return;
    if (!next) return setStatus("empty");
    setBusy(true);
    setStatus("idle");
    updateMyName(token, next)
      .then(() => { setName(next); setStatus("saved"); })
      .catch(() => setStatus("error"))
      .finally(() => setBusy(false));
  };

  // Login sessions carry no nationality, so read the stored value once when the screen opens.
  useEffect(() => {
    if (!token) return;
    getMe(token).then((m) => setNationalityState(m.nationality ?? null)).catch(() => undefined);
  }, [token]);

  const pickNationality = (code: string | null) => {
    if (!token || natBusy) return;
    setNatBusy(true);
    setMyNationality(token, code)
      .then(() => { setNationalityState(code); setNationality(code); setPickerOpen(false); })
      .catch(() => setStatus("error"))
      .finally(() => setNatBusy(false));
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
        <Button label={t("mypage.account.save")} busy={busy} disabled={draft.trim() === (me?.name ?? "")} onPress={save} />
      </GlassCard>
      <GlassCard>
        <Txt variant="caption" dim>{t("mypage.account.nationality")}</Txt>
        <Press onPress={() => setPickerOpen((v) => !v)} accessibilityLabel={t("mypage.account.nationality")}>
          <Txt>{nationality ? nationalityLabel(nationality, locale) : t("mypage.account.nationalityUnset")}</Txt>
        </Press>
        <Txt variant="caption" dim>{t("mypage.account.nationalityHint")}</Txt>
        {pickerOpen ? (
          <ScrollView style={{ maxHeight: 240 }}>
            <Press onPress={() => pickNationality(null)}>
              <Txt>{t("mypage.account.nationalityUnset")}</Txt>
            </Press>
            {NATIONALITY_CODES.map((code) => (
              <Press key={code} onPress={() => pickNationality(code)} accessibilityLabel={nationalityLabel(code, locale)}>
                <Txt>{nationalityLabel(code, locale)}</Txt>
              </Press>
            ))}
          </ScrollView>
        ) : null}
      </GlassCard>
      <GlassCard>
        <Button label={t("mypage.account.addresses")} kind="glass" onPress={() => router.push("/(shop)/account/addresses")} />
        <Button label={t("mypage.account.privacy")} kind="glass" onPress={() => router.push("/(shop)/settings/privacy")} />
        <Button label={t("mypage.account.withdraw")} kind="danger" onPress={() => router.push("/(shop)/account/withdraw")} />
      </GlassCard>
    </Screen>
  );
}
