import { Button, GlassCard, Press, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { Linking } from "react-native";
import { COPYRIGHT_NOTICE } from "@kovil/config/copyright";
import { useT } from "../../../src/i18n";

// Legal text is served by the web app (single source, versioned there); the app only links to it.
const WEB_ORIGIN = (process.env.EXPO_PUBLIC_WEB_ORIGIN ?? "").replace(/\/+$/, "");
const DOCS = ["terms", "privacy", "refund", "youth", "business"] as const;

export default function LegalSettingsScreen() {
  const { t } = useT();
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("legal.title")}</Txt>
      <GlassCard>
        {DOCS.map((kind) => (
          <Button
            key={kind}
            label={t(`legal.${kind}`)}
            kind="glass"
            disabled={!WEB_ORIGIN}
            onPress={() => void Linking.openURL(`${WEB_ORIGIN}/legal/${kind}`)}
          />
        ))}
      </GlassCard>
      <Txt variant="caption">{COPYRIGHT_NOTICE}</Txt>
    </Screen>
  );
}
