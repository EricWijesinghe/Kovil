import { Button, Txt } from "@kovil/ui";
import { View } from "react-native";
import { useT } from "../i18n";
import type { MarketingStamp } from "./prefs";

/** Separate from service notices (ADR-034). Shows when the current state was set. */
export function MarketingConsentCard({ granted, stamp, busy, onChange }: {
  granted: boolean; stamp: MarketingStamp | undefined; busy: boolean; onChange: (granted: boolean) => void;
}) {
  const { t, locale } = useT();
  const stampText = stamp
    ? t(stamp.kind === "granted" ? "notify.marketing.grantedAt" : "notify.marketing.withdrawnAt", {
      at: new Date(stamp.at).toLocaleString(locale),
    })
    : t("notify.marketing.never");
  return (
    <View style={{ gap: 8 }}>
      <Txt variant="bodyLg">{t("notify.marketing.title")}</Txt>
      <Txt variant="caption" dim>{t("notify.marketing.explain")}</Txt>
      <Txt variant="caption" dim>{stampText}</Txt>
      <Button
        label={t(granted ? "notify.marketing.withdraw" : "notify.marketing.grant")}
        kind={granted ? "glass" : "primary"}
        busy={busy}
        onPress={() => onChange(!granted)}
      />
    </View>
  );
}
