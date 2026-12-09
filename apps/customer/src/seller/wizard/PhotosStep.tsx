import { Button, Field, GlassCard, Icon, Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../../i18n";

/** Photos are https URLs for now: the contract has no upload endpoint. */
export function PhotosStep({ draft, set }: { draft: { photos: string[] }; set: (k: "photos", v: string[]) => void }) {
  const { t } = useT();
  const [url, setUrl] = useState("");
  const add = () => {
    const v = url.trim();
    if (!v) return;
    set("photos", [...draft.photos, v]);
    setUrl("");
  };
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.wizard.photosHint")}</Txt>
      <Field label={t("seller.wizard.photoUrl")} value={url} onChangeText={setUrl} autoCapitalize="none" keyboardType="url" />
      <Button label={t("seller.wizard.addPhoto")} kind="glass" onPress={add} />
      {draft.photos.map((p, i) => (
        <Press key={`${p}-${i}`} accessibilityLabel={t("seller.wizard.removePhoto")}
          onPress={() => set("photos", draft.photos.filter((_, j) => j !== i))}>
          <View style={{ flexDirection: "row", alignItems: "center", gap: space.xs }}>
            <Icon name="close" size={12} color={color.textDim} />
            <Txt variant="caption" dim numberOfLines={1}>{p}</Txt>
          </View>
        </Press>
      ))}
    </GlassCard>
  );
}

/** Titles (ko required, en optional), brand, category, price, fit, description. */
