import { Button, Failed, Field, GlassCard, Loading, Txt, color, space } from "@kovil/ui";
import { useCallback, useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { useAsyncData } from "../money/useAsyncData";
import { getSellerTitleTranslation, putSellerTitleOverride, type TitleTranslation } from "../wizard/sellerApi";
import { englishTitleError } from "./translationDraft";
import type { RegStepProps } from "./stepProps";

/** s-reg-5: Korean name, machine English name, editable English name (the edit wins), description preview. */
export function TranslationRegStep({ draft, productId }: RegStepProps) {
  const { t } = useT();
  const { token } = useSession();
  const fetcher = useCallback((tok: string) => getSellerTitleTranslation(tok, productId ?? ""), [productId]);
  const { state, reload } = useAsyncData(productId ? fetcher : null, token);

  if (!productId) {
    return (
      <GlassCard strong>
        <Txt dim>{t("seller.reg.translation.saveFirst")}</Txt>
      </GlassCard>
    );
  }
  if (state.status === "loading") return <Loading />;
  if (state.status === "error") return <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={reload} />;
  return <TranslationEditor productId={productId} koTitle={draft.title} preview={state.data} onSaved={reload} />;
}

function TranslationEditor({ productId, koTitle, preview, onSaved }: {
  productId: string;
  koTitle: string;
  preview: TitleTranslation;
  onSaved: () => void;
}) {
  const { t } = useT();
  const { token } = useSession();
  const [enTitle, setEnTitle] = useState(preview.titleEn);
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const save = async () => {
    const invalid = englishTitleError(enTitle);
    if (invalid) {
      setErrorKey(invalid);
      return;
    }
    setBusy(true);
    try {
      await putSellerTitleOverride(token, productId, enTitle.trim());
      setErrorKey(null);
      setBusy(false);
      onSaved();
    } catch {
      setErrorKey("saveFailed");
      setBusy(false);
    }
  };

  return (
    <GlassCard strong>
      <View style={styles.block}>
        <Txt variant="caption" dim>{t("seller.reg.translation.koTitle")}</Txt>
        <Txt>{koTitle}</Txt>
      </View>
      <Field label={t("seller.reg.translation.enTitle")} value={enTitle} onChangeText={setEnTitle} />
      <Txt variant="caption" dim>
        {preview.titleOverridden ? t("seller.reg.translation.overridden") : t("seller.reg.translation.auto")}
      </Txt>
      <View style={styles.block}>
        <Txt variant="caption" dim>{t("seller.reg.translation.descPreview")}</Txt>
        <Txt>{preview.descriptionEn || t("seller.reg.translation.noDescription")}</Txt>
      </View>
      <Txt variant="caption" dim>{t("seller.reg.translation.hint")}</Txt>
      {errorKey ? <Txt variant="caption" tone={color.danger}>{t(`seller.reg.translation.error.${errorKey}`)}</Txt> : null}
      <View style={styles.actions}>
        <Button label={t("seller.reg.translation.save")} kind="glass" onPress={save} busy={busy} />
      </View>
    </GlassCard>
  );
}

const styles = StyleSheet.create({
  block: { gap: space.xs },
  actions: { flexDirection: "row", justifyContent: "flex-end" },
});
