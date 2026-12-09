import { Button, Field, GlassCard, Press, Txt } from "@kovil/ui";
import { useState } from "react";
import { useT } from "../../i18n";
import type { RegStepProps } from "./stepProps";

/** s-reg-4: product photos as https URLs (the contract has no upload endpoint yet). The first one is the representative image. */
export function ImagesRegStep({ draft, set }: RegStepProps) {
  const { t } = useT();
  const [url, setUrl] = useState("");
  const add = () => {
    const v = url.trim();
    if (!v) return;
    set("images", [...draft.images, v]);
    setUrl("");
  };
  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.reg.images.hint")}</Txt>
      <Field label={t("seller.reg.images.url")} value={url} onChangeText={setUrl} autoCapitalize="none" keyboardType="url" />
      <Button label={t("seller.reg.images.add")} kind="glass" onPress={add} />
      {draft.images.map((u, i) => (
        <Press key={`${u}-${i}`} accessibilityLabel={t("seller.reg.images.remove")}
          onPress={() => set("images", draft.images.filter((_, j) => j !== i))}>
          <Txt variant="caption" dim numberOfLines={1}>{`${i === 0 ? t("seller.reg.images.representative") + " · " : ""}${u}`}</Txt>
        </Press>
      ))}
    </GlassCard>
  );
}
