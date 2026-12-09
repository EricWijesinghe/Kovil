import { Button, Failed, Field, GlassCard, ListSkeleton, Screen, Txt, color, space } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { Image, View } from "react-native";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import {
  editSellerTitleEn, getSellerTranslations, listImageTranslations, retranslateImage, skipImageTranslation,
  type ImageTranslation, type TranslationText,
} from "../../wizard/sellerApi";
import { replaceImage, skippedImage, titleEnError } from "./translationState";

type State =
  | { status: "loading" }
  | { status: "error" }
  | { status: "ready"; text: TranslationText; images: ImageTranslation[] };

/** Translation preview (S-09) and detail image original vs translation side by side (S-10). */
export default function ProductTranslationScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { id = "" } = useLocalSearchParams<{ id?: string }>();
  const [state, setState] = useState<State>({ status: "loading" });
  const [titleDraft, setTitleDraft] = useState("");
  const [notice, setNotice] = useState<string | null>(null);
  const [busy, setBusy] = useState<number | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let live = true;
    Promise.all([getSellerTranslations(token, id), listImageTranslations(token, id)])
      .then(([text, images]) => {
        if (!live) return;
        setTitleDraft(text.titleEn ?? "");
        setState({ status: "ready", text, images });
      })
      .catch(() => { if (live) setState({ status: "error" }); });
    return () => { live = false; };
  }, [token, id, attempt]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") {
    return <Screen><Failed text={t("seller.translation.loadFailed")} retryLabel={t("seller.translation.retry")} onRetry={() => { setState({ status: "loading" }); setAttempt((n) => n + 1); }} /></Screen>;
  }
  const { text, images } = state;

  const saveTitle = () => {
    const code = titleEnError(titleDraft);
    setNotice(code ? `seller.translation.${code}` : null);
    if (code) return;
    editSellerTitleEn(token, id, titleDraft.trim())
      .then((updated) => { setTitleDraft(updated.titleEn ?? ""); setState({ status: "ready", text: updated, images }); })
      .catch(() => setNotice("seller.translation.titleInvalid"));
  };

  const withImage = (position: number, run: () => Promise<ImageTranslation | null>, local: (i: ImageTranslation) => ImageTranslation) => {
    setBusy(position);
    const current = images.find((i) => i.position === position);
    run()
      .then((saved) => setState((s) => (s.status === "ready" && current
        ? { ...s, images: replaceImage(s.images, saved ?? local(current)) } : s)))
      .catch(() => setNotice("seller.translation.imgFailed"))
      .finally(() => setBusy(null));
  };
  const retranslate = (position: number) =>
    withImage(position, () => retranslateImage(token, id, position), (i) => i);
  const skip = (position: number) =>
    withImage(position, () => skipImageTranslation(token, id, position).then(() => null), skippedImage);

  const titleLabel = text.titleEdited ? t("seller.translation.editedEn") : t("seller.translation.autoEn");
  return (
    <Screen>
      <Txt variant="title">{t("seller.translation.title")}</Txt>
      <GlassCard strong>
        <Txt variant="caption" dim>{t("seller.translation.original")}</Txt>
        <Txt variant="bodyLg">{text.sourceTitle}</Txt>
        <Txt variant="caption" dim>{titleLabel}</Txt>
        <Txt variant="bodyLg">{text.titleEn ?? t("seller.translation.notTranslated")}</Txt>
        <Txt variant="caption" dim>{t("seller.translation.titleEn")}</Txt>
        <Field value={titleDraft} onChangeText={setTitleDraft} />
        {notice ? <Txt variant="caption" tone={color.danger}>{t(notice)}</Txt> : null}
        <Button label={t("seller.translation.saveTitle")} kind="glass" onPress={saveTitle} />
        <Txt variant="caption" dim>{t("seller.translation.titleEditHint")}</Txt>
        <Txt variant="caption" dim>{t("seller.translation.descPreview")}</Txt>
        <Txt variant="body">{text.descriptionEn ?? t("seller.translation.notTranslated")}</Txt>
      </GlassCard>
      <Txt variant="title">{t("seller.translation.imagesTitle")}</Txt>
      {images.map((img) => (
        <GlassCard key={img.position}>
          <View style={{ flexDirection: "row", gap: space.sm }}>
            <View style={{ flex: 1, gap: space.xs }}>
              <Txt variant="caption" dim>{t("seller.translation.imgOriginal")}</Txt>
              <Image source={{ uri: img.url }} style={{ width: "100%", aspectRatio: 3 / 4 }} />
            </View>
            <View style={{ flex: 1, gap: space.xs }}>
              <Txt variant="caption" dim>{t("seller.translation.imgTranslated")} · {t(STATUS_KEY[img.status])}</Txt>
              {img.translatedUrl ? <Image source={{ uri: img.translatedUrl }} style={{ width: "100%", aspectRatio: 3 / 4 }} /> : null}
            </View>
          </View>
          <Button label={t("seller.translation.retranslate")} kind="glass" busy={busy === img.position}
            onPress={() => retranslate(img.position)} />
          <Button label={t("seller.translation.skipTranslation")} kind="glass" disabled={busy !== null}
            onPress={() => skip(img.position)} />
        </GlassCard>
      ))}
    </Screen>
  );
}

const STATUS_KEY: Record<ImageTranslation["status"], string> = {
  TRANSLATED: "seller.translation.imgTranslatedOk",
  UNAVAILABLE: "seller.translation.imgUnavailable",
  NONE: "seller.translation.imgNone",
};
