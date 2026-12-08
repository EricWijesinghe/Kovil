import { color, GlassCard, Press, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../i18n";

type Tab = "translated" | "original";

/** C-07: translated copy by default; Korean original one tap away. Original governs disputes. */
export function TermsDoc({ title }: { title: string }) {
  const { t } = useT();
  const [tab, setTab] = useState<Tab>("translated");
  const tabs: Tab[] = ["translated", "original"];
  return (
    <GlassCard strong style={{ padding: space.xl, gap: space.md }}>
      <Txt variant="title">{title}</Txt>
      <Txt variant="caption" dim>{t("auth.terms.disputeNotice")}</Txt>
      <View style={{ flexDirection: "row", gap: space.sm }}>
        {tabs.map((key) => (
          <Press key={key} onPress={() => setTab(key)} accessibilityRole="tab" accessibilityState={{ selected: tab === key }}>
            <Txt variant="caption" tone={tab === key ? color.brand.text : color.textDim}>{t(`auth.terms.tab.${key}`)}</Txt>
          </Press>
        ))}
      </View>
      <Txt dim>{t(tab === "translated" ? "auth.terms.body.translated" : "auth.terms.body.original")}</Txt>
    </GlassCard>
  );
}
