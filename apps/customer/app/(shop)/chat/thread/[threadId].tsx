import { Button, Failed, Field, GlassCard, ListSkeleton, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { Redirect, router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { markChatThreadRead } from "../../../../src/api/buyerChat";
import { listChatMessages, sendChatMessage, type ChatLocale, type ChatMessageView } from "../../../../src/api/sellerChat";
import { DEMO, USE_MOCK } from "../../../../src/api/config";
import { ChatBubble } from "../../../../src/chat/ChatBubble";
import { isSellerReplyDelayed } from "../../../../src/chat/buyerChat";
import { useT } from "../../../../src/i18n";
import { useSession } from "../../../../src/session/SessionProvider";
import { bubbleSide, validateReplyBody } from "../../../../src/seller/chat";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatMessageView[] };

/** Buyer chat room (C-32, C-34): translated bubbles with tap-to-original, 24h no-reply banner. */
export default function BuyerChatRoomScreen() {
  const { t, locale } = useT();
  const { token, me } = useSession();
  const { threadId = "" } = useLocalSearchParams<{ threadId: string }>();
  const chatLocale: ChatLocale = locale === "ko" ? "ko" : "en";
  const meId = String(me?.id ?? "");
  const [state, setState] = useState<State>({ status: "loading" });
  const [open, setOpen] = useState<ReadonlySet<string>>(new Set());
  const [draft, setDraft] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [sending, setSending] = useState(false);
  const [sendFailed, setSendFailed] = useState(false);

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listChatMessages(token, threadId, chatLocale)
      .then((items) => {
        setState({ status: "ready", items });
        // Read receipt is best-effort: the room still works if marking read fails.
        markChatThreadRead(token, threadId).catch(() => undefined);
      })
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, threadId, chatLocale]);

  const toggleOriginal = (id: string) =>
    setOpen((current) => {
      const next = new Set(current);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });

  const send = () => {
    const problem = validateReplyBody(draft);
    setError(problem);
    if (problem || !token) return;
    setSending(true);
    setSendFailed(false);
    sendChatMessage(token, threadId, draft.trim())
      .then((sent) => {
        setDraft("");
        setState((s) => (s.status === "ready" ? { status: "ready", items: [...s.items, sent] } : s));
      })
      .catch(() => setSendFailed(true))
      .finally(() => setSending(false));
  };

  if (!token) return <Redirect href="/sign-in" />;
  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("chat.room.loadError")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const delayed = isSellerReplyDelayed(state.items, meId, Date.now());
  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("chat.room.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("chat.list.sellerThread")}</Txt>
      <Txt variant="caption" dim>{t("chat.room.system")}</Txt>
      {delayed ? (
        <GlassCard>
          <Txt>{t("chat.room.delayed")}</Txt>
        </GlassCard>
      ) : null}
      {state.items.map((m) => (
        <ChatBubble key={m.id} message={m} own={bubbleSide(m, meId) === "own"} showOriginal={open.has(m.id)}
          onToggleOriginal={() => toggleOriginal(m.id)} />
      ))}
      <Field label={t("chat.room.composeLabel")} placeholder={t("chat.room.composePlaceholder")} value={draft} multiline
        maxLength={2000} error={error ? t(error) : undefined} onChangeText={setDraft} />
      <View style={{ gap: space.sm }}>
        <Button label={t("chat.room.send")} busy={sending} onPress={send} />
        {sendFailed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("chat.room.sendError")}</Txt> : null}
      </View>
    </Screen>
  );
}
