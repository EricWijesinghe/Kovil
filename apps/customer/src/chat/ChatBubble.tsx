import { Press, Txt, color, radius, space } from "@kovil/ui";
import { View } from "react-native";
import type { ChatMessageView } from "../api/sellerChat";
import { useT } from "../i18n";
import { canShowOriginal } from "./buyerChat";

/** Own bubbles are ink, the other party's are solid grey. Translated text can flip to the original (C-32). */
export function ChatBubble({ message, own, showOriginal, onToggleOriginal }: {
  message: ChatMessageView;
  own: boolean;
  showOriginal: boolean;
  onToggleOriginal: () => void;
}) {
  const { t } = useT();
  const text = own ? color.action.onBg : color.text;
  const offerOriginal = canShowOriginal(message);
  return (
    <View style={{ alignSelf: own ? "flex-end" : "flex-start", maxWidth: "80%", gap: space.xs }}>
      <View style={{ backgroundColor: own ? color.action.bg : color.solidGlass, borderRadius: radius.lg, padding: space.md, gap: space.xs }}>
        <Txt tone={text}>{showOriginal ? message.originalBody : message.body}</Txt>
        {offerOriginal ? (
          <Press onPress={onToggleOriginal} accessibilityRole="button" accessibilityLabel={t(showOriginal ? "chat.room.hideOriginal" : "chat.room.seeOriginal")}>
            <Txt variant="caption" tone={text}>
              {`${t("chat.room.translated")} · ${t(showOriginal ? "chat.room.hideOriginal" : "chat.room.seeOriginal")}`}
            </Txt>
          </Press>
        ) : null}
      </View>
      {showOriginal && offerOriginal ? <Txt variant="caption" dim>{t("chat.room.originalLabel")}</Txt> : null}
    </View>
  );
}
