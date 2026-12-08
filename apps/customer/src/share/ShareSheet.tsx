import { Glass, GlassSheet, Press, Txt, radius, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { Share, View } from "react-native";
import { useT } from "../i18n";

export interface ShareSheetProps {
  visible: boolean;
  onClose: () => void;
  url: string;
  title: string;
  priceLabel: string;
}

/** Share sheet (C-30): product preview, copy the share link, or hand off to the system share. */
export function ShareSheet({ visible, onClose, url, title, priceLabel }: ShareSheetProps) {
  const { t } = useT();
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    if (!visible) setCopied(false);
  }, [visible]);

  const copy = () => {
    // shortcut: native copy reuses the system share sheet until a clipboard module is added; web uses navigator.clipboard.
    const web = typeof navigator !== "undefined" ? navigator.clipboard : undefined;
    const done: Promise<unknown> = web ? web.writeText(url) : Share.share({ message: url });
    // A rejected promise here is the user dismissing the system sheet, so the copied state stays off.
    void done.then(() => setCopied(true)).catch(() => undefined);
  };

  const more = () => void Share.share({ message: `${title} · ${priceLabel}\n${url}` }).catch(() => undefined);

  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={{ gap: space.md, padding: space.xl }}>
        <Txt variant="title">{t("shareSheet.title")}</Txt>
        <Txt variant="caption" faint>{`${title} · ${priceLabel}`}</Txt>
        <Txt variant="caption" faint>{url}</Txt>
        <Press onPress={copy} accessibilityLabel={t("shareSheet.copy")}>
          <Glass radius={radius.pill} strong style={{ padding: space.md }}>
            <Txt>{copied ? t("shareSheet.copied") : t("shareSheet.copy")}</Txt>
          </Glass>
        </Press>
        <Press onPress={more} accessibilityLabel={t("shareSheet.more")}>
          <Glass radius={radius.pill} strong style={{ padding: space.md }}>
            <Txt>{t("shareSheet.more")}</Txt>
          </Glass>
        </Press>
      </View>
    </GlassSheet>
  );
}
