import { color, GlassCard, Press, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../i18n";

export type TermsDocItem = "terms" | "privacy" | "marketing";
type Tab = "translated" | "original";

/** C-07: translation in the user's language by default; the Korean original one tap away. Original governs disputes. */
export function TermsDoc({ item }: { item: TermsDocItem }) {
  const { t } = useT();
  const [tab, setTab] = useState<Tab>("translated");
  const tabs: Tab[] = ["translated", "original"];
  return (
    <GlassCard strong style={{ padding: space.xl, gap: space.md }}>
      <Txt variant="title">{t(`auth.terms.doc.${item}.title`)}</Txt>
      <Txt variant="caption" dim>{t("auth.terms.disputeNotice")}</Txt>
      <View style={{ flexDirection: "row", gap: space.sm }}>
        {tabs.map((key) => (
          <Press key={key} onPress={() => setTab(key)} accessibilityRole="tab" accessibilityState={{ selected: tab === key }}>
            <Txt variant="caption" tone={tab === key ? color.brand.text : color.textDim}>{t(`auth.terms.tab.${key}`)}</Txt>
          </Press>
        ))}
      </View>
      <Txt dim>{t(`auth.terms.doc.${item}.${tab}`)}</Txt>
    </GlassCard>
  );
}
