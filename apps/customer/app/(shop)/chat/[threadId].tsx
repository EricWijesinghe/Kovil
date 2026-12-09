import { Button, Failed, Field, Glass, ListSkeleton, Press, Screen, Txt, color, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { Image, StyleSheet, View } from "react-native";
import { listChatMessages, listChatThreads, markChatRead, sendChatMessage, type ChatMessageView, type ChatThreadView } from "../../../src/api/sellerChat";
import { bubbleText, threadTitle } from "../../../src/chat/chatModel";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { bubbleSide, validateReplyBody } from "../../../src/seller/chat";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; thread: ChatThreadView; items: ChatMessageView[] };

/** Buyer-seller chat room (C-31): pinned product card, own bubbles in black, seller bubbles grey, translated text with "See original". */
export default function ChatRoomScreen() {
  const { threadId = "" } = useLocalSearchParams<{ threadId: string }>();
  const { t } = useT();
  const { token, me } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const [original, setOriginal] = useState<ReadonlySet<string>>(new Set());
  const [draft, setDraft] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const [sendFailed, setSendFailed] = useState(false);

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    Promise.all([listChatThreads(token), listChatMessages(token, threadId)])
      .then(([threads, items]) => {
        const thread = threads.find((th) => th.id === threadId);
        if (!thread) return setState({ status: "error" });
        void markChatRead(token, threadId).catch(() => undefined); // read mark is best-effort
        setState({ status: "ready", thread, items });
      })
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, threadId]);

  const send = () => {
    const problem = validateReplyBody(draft);
    setError(problem);
    if (problem || !token || state.status !== "ready") return;
    setSending(true);
    setSendFailed(false);
    sendChatMessage(token, threadId, draft.trim())
      .then((sent) => {
        setDraft("");
        setState((s) => (s.status === "ready" ? { ...s, items: [...s.items, sent] } : s));
      })
      .catch(() => setSendFailed(true))
      .finally(() => setSending(false));
  };

  const toggleOriginal = (id: string) =>
    setOriginal((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("chat.roomUnavailable")} retryLabel={t("chat.retry")} onRetry={load} /></Screen>;
  const { thread, items } = state;
  const myId = me?.id ?? "";
  return (
    <Screen>
      <Txt variant="title">{threadTitle(thread, t("chat.sellerFallback"))}</Txt>
      {thread.product ? (
        <Press onPress={() => router.push(`/product/${thread.product?.id ?? ""}`)} accessibilityRole="link" accessibilityLabel={t("chat.productOpen")}>
          <Glass radius={radius.lg} style={styles.card}>
            {thread.product.imageUrl ? <Image source={{ uri: thread.product.imageUrl }} style={styles.thumb} accessibilityIgnoresInvertColors /> : null}
            <Txt numberOfLines={2} style={styles.cardTitle}>{thread.product.title}</Txt>
          </Glass>
        </Press>
      ) : null}
      {items.map((m) => {
        const own = bubbleSide(m, myId) === "own";
        const text = bubbleText(m, own, original.has(m.id));
        return (
          <View key={m.id} style={[styles.bubbleWrap, { alignSelf: own ? "flex-end" : "flex-start" }]}>
            <View style={[styles.bubble, own ? styles.mine : styles.theirs]}>
              <Txt tone={own ? color.action.onBg : color.text}>{text.shown}</Txt>
            </View>
            {text.canToggle ? (
              <Press onPress={() => toggleOriginal(m.id)} accessibilityRole="button">
                <Txt variant="caption" faint>{original.has(m.id) ? t("chat.showTranslation") : t("chat.seeOriginal")}</Txt>
              </Press>
            ) : null}
          </View>
        );
      })}
      <Field label={t("chat.composeLabel")} value={draft} multiline maxLength={2000} error={error ? t(error) : undefined} onChangeText={setDraft} />
      <Button label={t("chat.send")} busy={sending} onPress={send} />
      {sendFailed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("chat.sendFailed")}</Txt> : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  card: { flexDirection: "row", alignItems: "center", gap: space.md, padding: space.md },
  thumb: { width: 56, height: 56, borderRadius: radius.sm },
  cardTitle: { flex: 1 },
  bubbleWrap: { maxWidth: "80%", gap: space.xs },
  bubble: { borderRadius: radius.lg, paddingVertical: space.sm, paddingHorizontal: space.md },
  mine: { backgroundColor: color.action.bg },
  theirs: { backgroundColor: color.solidGlass },
});
