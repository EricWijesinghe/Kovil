import { Button, Chip, Empty, Failed, Field, GlassCard, ListSkeleton, Screen, space, Txt, color } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { Pressable, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { listChatMessages, sendChatMessage, type ChatMessageView } from "../../../api/sellerChat";
import { DEMO, USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { FREQUENT_REPLY_KEYS, SELLER_READING_LANG, bubbleSide, bubbleText, validateReplyBody } from "../../chat";
import { actionBarPaddingBottom } from "../../motion";
import { useSellerAction } from "../../useSellerAction";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatMessageView[] };

/** Seller chat thread on mobile: buyer and seller bubbles, frequent-reply chips above the composer. */
export default function SellerChatScreen() {
  const { t } = useT();
  const { token, me } = useSession();
  const { threadId = "" } = useLocalSearchParams<{ threadId: string }>();
  const [state, setState] = useState<State>({ status: "loading" });
  const [draft, setDraft] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [revealed, setRevealed] = useState<Record<string, boolean>>({});
  const { busy, failed, run } = useSellerAction(() => undefined);
  const insets = useSafeAreaInsets();

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listChatMessages(token, threadId, SELLER_READING_LANG)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, threadId]);

  const send = () => {
    const problem = validateReplyBody(draft);
    setError(problem);
    if (problem || !token) return;
    void run(async () => {
      const sent = await sendChatMessage(token, threadId, draft.trim());
      setDraft("");
      setState((s) => (s.status === "ready" ? { status: "ready", items: [...s.items, sent] } : s));
    });
  };

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerChat.title")}</Txt>
      {state.items.length === 0 ? <Empty text={t("sellerChat.empty")} /> : null}
      {state.items.map((m) => {
        const { text, original } = bubbleText(m, me?.id ?? "");
        const showOriginal = original !== null && revealed[m.id] === true;
        return (
          <View key={m.id} style={{ alignSelf: bubbleSide(m, me?.id ?? "") === "own" ? "flex-end" : "flex-start" }}>
            <Pressable accessibilityRole={original ? "button" : undefined} disabled={original === null}
              onPress={() => setRevealed((r) => ({ ...r, [m.id]: !showOriginal }))}>
              <GlassCard>
                {original !== null ? <Txt variant="caption" dim>{t("sellerChat.translated")}</Txt> : null}
                <Txt>{text}</Txt>
                {showOriginal ? <Txt variant="caption" dim>{t("sellerChat.original")}: {original}</Txt> : null}
              </GlassCard>
            </Pressable>
          </View>
        );
      })}
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>
        {FREQUENT_REPLY_KEYS.map((key) => (
          <Chip key={key} label={t(key)} onPress={() => setDraft(t(key))} />
        ))}
      </View>
      <Txt variant="caption" dim>{t("sellerChat.composeHint")}</Txt>
      <Field label={t("sellerChat.composeLabel")} value={draft} multiline maxLength={2000}
        error={error ? t(error) : undefined} onChangeText={setDraft} />
      <View style={{ gap: space.sm, paddingBottom: actionBarPaddingBottom(0, insets.bottom) }}>
        <Button label={t("sellerChat.send")} busy={busy} onPress={send} />
        {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
      </View>
    </Screen>
  );
}
