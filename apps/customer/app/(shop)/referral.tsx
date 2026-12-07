import { Button, Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useEffect, useState } from "react";
import { Share } from "react-native";
import { getMyReferral, type ReferralSummary } from "../../src/api/referral";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";

/** Invite friends: shows the caller's code, share link, and rewards earned. Rewards pay after 구매확정. */
export default function ReferralScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [summary, setSummary] = useState<ReferralSummary | null>(null);
  const [failed, setFailed] = useState(false);

  const load = () => {
    if (!token) return setFailed(true);
    setFailed(false);
    getMyReferral(token).then(setSummary).catch(() => setFailed(true));
  };
  useEffect(load, [token]);

  const shareLink = summary ? `${process.env.EXPO_PUBLIC_WEB_ORIGIN ?? ""}${summary.path}` : "";
  const invite = () => {
    if (summary) void Share.share({ message: t("referral.shareMessage", { link: shareLink }) });
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("referral.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("referral.title")}</Txt>
      {failed ? <Failed text={t("referral.error.load")} retryLabel={t("c.retry")} onRetry={load} /> : null}
      {!summary && !failed ? <Loading /> : null}
      {summary ? (
        <>
          <GlassCard strong>
            <Txt variant="caption" dim>{t("referral.codeLabel")}</Txt>
            <Txt variant="title">{summary.code}</Txt>
            <Txt variant="caption" dim>{t("referral.explain")}</Txt>
            <Button label={t("referral.invite")} onPress={invite} />
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("referral.earned", { count: summary.rewardedCount, points: summary.earnedPoints })}</Txt>
          </GlassCard>
        </>
      ) : null}
    </Screen>
  );
}
