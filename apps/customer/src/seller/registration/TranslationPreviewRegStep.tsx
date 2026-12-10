import { Button, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { editProductTranslation, getProductTranslation, type TranslationView } from "../wizard/sellerApi";
import { displayedDescription, displayedTitle } from "./translationPreview";
import type { RegStepProps } from "./stepProps";

/** s-reg-5: Korean name, machine English (struck through), the seller's English edit, description preview. */
export function TranslationPreviewRegStep({ draft, productId }: RegStepProps) {
  const { t } = useT();
  const { token } = useSession();
  const [view, setView] = useState<TranslationView | null>(null);
  const [edit, setEdit] = useState("");
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (productId === null) return;
    let live = true;
    getProductTranslation(token, productId, "en")
      .then((v) => {
        if (!live) return;
        setView(v);
        setEdit(v.titleEdited ?? "");
      })
      .catch(() => live && setFailed(true));
    return () => {
      live = false;
    };
  }, [productId, token]);

  if (productId === null) return <Txt variant="caption" dim>{t("seller.reg.translation.saveFirst")}</Txt>;

  const save = async (title: string) => {
    setBusy(true);
    setFailed(false);
    try {
      const next = await editProductTranslation(token, productId, "en", { title });
      setView(next);
      setEdit(next.titleEdited ?? "");
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassCard strong>
      <Field label={t("seller.reg.translation.korean")} value={draft.title} editable={false} />
      {view ? (
        <View style={styles.block}>
          <Txt variant="caption" dim>{t("seller.reg.translation.auto")}</Txt>
          <Txt style={styles.struck}>{view.titleAuto ?? "–"}</Txt>
          <Field label={t("seller.reg.translation.edited")} value={edit} onChangeText={setEdit} />
          <Txt variant="caption" dim>{t("seller.reg.translation.shown")}: {displayedTitle(view)}</Txt>
          <View style={styles.actions}>
            <Button label={t("seller.reg.translation.revert")} kind="glass" busy={busy} onPress={() => save("")} />
            <Button label={t("seller.reg.translation.save")} busy={busy} onPress={() => save(edit)} />
          </View>
          <Txt variant="caption" dim>{t("seller.reg.translation.descriptionPreview")}</Txt>
          <Txt variant="caption">{displayedDescription(view)}</Txt>
        </View>
      ) : null}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.reg.translation.failed")}</Txt> : null}
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  block: { gap: space.sm },
  struck: { textDecorationLine: "line-through" },
  actions: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
