import { Chip, Field, GlassCard, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { EXPOSURE_KEYS, parseTags, type ExposureKey } from "./regDraft";
import { toggleValue, type RegStepProps } from "./stepProps";

/** Options per attribute group. Values are stored; labels come from i18n. */
export const EXPOSURE_OPTIONS: Record<ExposureKey, readonly string[]> = {
  style: ["minimal", "casual", "lovely", "street", "office"],
  season: ["spring", "summer", "autumn", "winter"],
  gender: ["female", "male", "unisex"],
  ageGroup: ["teens", "twenties", "thirties", "forties"],
  bodyType: ["slim", "regular", "curvy", "tall", "petite"],
  material: ["wool", "cotton", "poly", "leather", "knit"],
};

/** s-reg-6: exposure attributes (style, season, audience, body, material) and tags. */
export function ExposureRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  const [tagText, setTagText] = useState(() => draft.tags.join(", "));
  const toggle = (key: ExposureKey, value: string) => set("exposure", { ...draft.exposure, [key]: toggleValue(draft.exposure[key], value) });
  const onTags = (raw: string) => {
    setTagText(raw);
    set("tags", parseTags(raw));
  };
  return (
    <GlassCard strong>
      {EXPOSURE_KEYS.map((key) => (
        <View key={key} style={{ gap: space.sm }}>
          <Txt variant="caption" dim>{t(`seller.reg.exposure.label.${key}`)}</Txt>
          <View style={styles.row}>
            {EXPOSURE_OPTIONS[key].map((opt) => (
              <Chip key={opt} label={t(`seller.reg.exposure.option.${key}.${opt}`)} selected={draft.exposure[key].includes(opt)} onPress={() => toggle(key, opt)} />
            ))}
          </View>
        </View>
      ))}
      <View style={{ gap: space.xs }}>
        <Field label={t("seller.reg.exposure.tags")} value={tagText} autoCapitalize="none" onChangeText={onTags} />
        <Txt variant="caption" dim>{t("seller.reg.exposure.tagsHelp")}</Txt>
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
