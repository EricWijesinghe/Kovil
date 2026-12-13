import { Button, Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { ChannelRows } from "../../../src/notifications/ChannelRows";
import { MarketingConsentCard } from "../../../src/notifications/MarketingConsentCard";
import { TopicSwitch } from "../../../src/notifications/TopicSwitch";
import { latestMarketingConsent, marketingStamp, topicPatch } from "../../../src/notifications/prefs";
import { useNotificationSettings } from "../../../src/notifications/useNotificationSettings";
import { KindRows } from "../../../src/notifications/KindRows";
import { WebPushCard } from "../../../src/notifications/WebPushCard";
import { useKindPreferences } from "../../../src/notifications/useKindPreferences";

/** Orders, Chat, Community and marketing notices, kept apart (ADR-034). Marketing channels are inert without consent. */
export default function NotificationSettingsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, busy, reload, patchPrefs, changeMarketing } = useNotificationSettings(token);
  const kinds = useKindPreferences(token);

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("notify.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("notify.error.load")} retryLabel={t("c.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? (
        <>
          <GlassCard>
            <Txt variant="bodyLg">{t("notify.kind.title")}</Txt>
            <Txt variant="caption" dim>{t("notify.kind.explain")}</Txt>
            {kinds.state.status === "ready" ? (
              <KindRows items={kinds.state.items} disabled={kinds.busy} onToggle={kinds.toggle} />
            ) : null}
            {kinds.state.status === "error" ? <Failed text={t("notify.error.load")} retryLabel={t("c.retry")} onRetry={kinds.reload} /> : null}
            {kinds.state.status === "ready" && kinds.state.saveFailed ? <Txt variant="caption" tone={color.danger}>{t("notify.error.save")}</Txt> : null}
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("notify.service.title")}</Txt>
            <Txt variant="caption" dim>{t("notify.service.explain")}</Txt>
            <ChannelRows channels={state.prefs.serviceChannels} disabled={busy} onChange={(serviceChannels) => patchPrefs({ serviceChannels })} />
            <WebPushCard />
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("notify.topics.title")}</Txt>
            <TopicSwitch
              label={t("notify.topic.chat")}
              value={state.prefs.chatEnabled}
              disabled={busy}
              onChange={(on) => patchPrefs(topicPatch("chat", on))}
            />
            <TopicSwitch
              label={t("notify.topic.community")}
              value={state.prefs.communityEnabled}
              disabled={busy}
              onChange={(on) => patchPrefs(topicPatch("community", on))}
            />
          </GlassCard>
          <GlassCard strong>
            <MarketingConsentCard
              granted={state.prefs.marketingConsented}
              stamp={marketingStamp(latestMarketingConsent(state.consents))}
              busy={busy}
              onChange={changeMarketing}
            />
          </GlassCard>
          <GlassCard>
            <Txt variant="bodyLg">{t("notify.marketing.channelsTitle")}</Txt>
            <Txt variant="caption" dim>{t("notify.marketing.smsHint")}</Txt>
            <ChannelRows
              channels={state.prefs.marketingChannels}
              disabled={busy || !state.prefs.marketingConsented}
              onChange={(marketingChannels) => patchPrefs({ marketingChannels })}
            />
            {!state.prefs.marketingConsented ? <Txt variant="caption" dim>{t("notify.marketing.needsConsent")}</Txt> : null}
            <Txt variant="caption" dim>
              {t("notify.quiet.note", { start: state.prefs.quietHours.start, end: state.prefs.quietHours.end })}
            </Txt>
          </GlassCard>
          <Txt variant="caption" dim>{t("notify.footnote.emailFallback")}</Txt>
          {state.saveFailed ? <Txt variant="caption" tone={color.danger}>{t("notify.error.save")}</Txt> : null}
          <Button label={t("notify.refresh")} kind="glass" disabled={busy} onPress={reload} />
        </>
      ) : null}
    </Screen>
  );
}
