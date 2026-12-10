import { Button, GlassCard, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { Image, StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import {
  listImageTranslations, retranslateImage, skipImageTranslation, type ImageTranslation,
} from "../wizard/sellerApi";
import { imageStatusKey, replaceImage, shownTranslation } from "./imageTranslation";
import type { RegStepProps } from "./stepProps";

/** s-reg-4: original and translated detail images side by side, with status, re-translate and skip. */
export function ImageTranslationRegStep({ productId }: RegStepProps) {
  const { t } = useT();
  const { token } = useSession();
  const [items, setItems] = useState<ImageTranslation[]>([]);
  const [failed, setFailed] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);

  useEffect(() => {
    if (productId === null) return;
    let live = true;
    listImageTranslations(token, productId, "en")
      .then((list) => live && setItems(list))
      .catch(() => live && setFailed(true));
    return () => {
      live = false;
    };
  }, [productId, token]);

  if (productId === null) return <Txt variant="caption" dim>{t("seller.reg.image.saveFirst")}</Txt>;

  const act = async (imageId: number, run: () => Promise<ImageTranslation>) => {
    setBusyId(imageId);
    setFailed(false);
    try {
      const next = await run();
      setItems((list) => replaceImage(list, next));
    } catch {
      setFailed(true);
    } finally {
      setBusyId(null);
    }
  };

  return (
    <GlassCard strong>
      <Txt variant="caption" dim>{t("seller.reg.image.intro")}</Txt>
      {items.map((item) => (
        <View key={item.imageId} style={styles.pair}>
          <View style={styles.col}>
            <Txt variant="caption" dim>{t("seller.reg.image.original")}</Txt>
            <Image source={{ uri: item.sourceUrl }} style={styles.photo} />
          </View>
          <View style={styles.col}>
            <Txt variant="caption" dim>{t("seller.reg.image.translated")} · {t(imageStatusKey(item))}</Txt>
            <Image source={{ uri: shownTranslation(item) }} style={styles.photo} />
            <View style={styles.actions}>
              <Button label={t("seller.reg.image.retranslate")} kind="glass" busy={busyId === item.imageId}
                onPress={() => act(item.imageId, () => retranslateImage(token, productId, "en", item.imageId))} />
              <Button label={t("seller.reg.image.skip")} kind="glass" busy={busyId === item.imageId}
                onPress={() => act(item.imageId, () => skipImageTranslation(token, productId, "en", item.imageId))} />
            </View>
          </View>
        </View>
      ))}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.reg.image.failed")}</Txt> : null}
      <Txt variant="caption" dim>{t("seller.reg.image.reuseNote")}</Txt>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  pair: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  col: { flex: 1, minWidth: 140, gap: space.xs },
  photo: { width: "100%", aspectRatio: 3 / 4, borderRadius: 8 },
  actions: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
