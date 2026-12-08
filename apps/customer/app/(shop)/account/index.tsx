import { Button, Field, GlassCard, Press, Screen, Txt, color } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useState } from "react";
import { updateMyName } from "../../../src/api/commerce";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

const NAME_MAX = 100;

/** Account: edit display name, then links to addresses, privacy centre and leaving the platform. */
export default function AccountScreen() {
  const { t } = useT();
  const { token, me, setName } = useSession();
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
        <Button label={t("mypage.account.addresses")} kind="glass" onPress={() => router.push("/(shop)/account/addresses")} />
        <Button label={t("mypage.account.privacy")} kind="glass" onPress={() => router.push("/(shop)/settings/privacy")} />
        <Button label={t("mypage.account.withdraw")} kind="danger" onPress={() => router.push("/(shop)/account/withdraw")} />
      </GlassCard>
    </Screen>
  );
}
