import { useState } from "react";
import { View } from "react-native";
import { useRouter } from "expo-router";
import { Button, Chip, Screen, Txt, space } from "@kovil/ui";
import { useT, deviceLocaleTags } from "../src/i18n";
import { LOCALES, pickLocale, type Locale } from "../src/i18n/resolve";

/** First-run language picker (c-lang-first, C-02): device language pre-selected, one Continue tap finishes. */
export default function FirstRunLanguage() {
  const router = useRouter();
  const { t, setLocale } = useT();
  const [picked, setPicked] = useState<Locale>(() => pickLocale(deviceLocaleTags()));

  const finish = () => {
    setLocale(picked);
    router.replace("/(shop)/(tabs)");
  };

  return (
    <Screen scroll={false} bottomInset={0}>
      <View style={{ flex: 1, justifyContent: "center", gap: space.lg }}>
        <Txt variant="title">{t("c.language")}</Txt>
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          {LOCALES.map((l) => (
            <Chip key={l} label={t(`shop.localeName.${l}`)} selected={l === picked} onPress={() => setPicked(l)} />
          ))}
        </View>
        <Button label={t("cn.next")} onPress={finish} />
      </View>
    </Screen>
  );
}
