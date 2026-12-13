import { Button, GlassCard, Press, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { Linking } from "react-native";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";
import { useAppConfig } from "@kovil/config/app-config";
import { businessLines, legalDocUrl, type LegalKind } from "../../../src/config/appConfig";
import { useT } from "../../../src/i18n";

// Legal text is served by the web app (single source, versioned there); the app only links to it.
// Terms and privacy links prefer the URLs the developer set in the console (app-config).
const WEB_ORIGIN = (process.env.EXPO_PUBLIC_WEB_ORIGIN ?? "").replace(/\/+$/, "");
const DOCS: readonly LegalKind[] = ["terms", "privacy", "refund", "youth", "business"];

export default function LegalSettingsScreen() {
  const { t } = useT();
  const config = useAppConfig();
  const lines = businessLines(config);
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("legal.title")}</Txt>
      <GlassCard>
        {DOCS.map((kind) => {
          const url = legalDocUrl(kind, config, WEB_ORIGIN);
          return (
            <Button
              key={kind}
              label={t(`legal.${kind}`)}
              kind="glass"
              disabled={url === null}
              onPress={() => {
                if (url) void Linking.openURL(url);
              }}
            />
          );
        })}
      </GlassCard>
      {lines.map((line) => (
        <Txt key={line} variant="caption" dim>{line}</Txt>
      ))}
      <Txt variant="caption">{COPYRIGHT_NOTICE}</Txt>
    </Screen>
  );
}
