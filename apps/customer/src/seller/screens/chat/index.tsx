import { Badge, Button, Chip, Empty, Failed, Field, GlassCard, ListSkeleton, Screen, space, Txt, color } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";
import { listChatMessages, sendChatMessage, type ChatMessageView } from "../../../api/sellerChat";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useSellerStrings } from "../../sellerStrings";
import { FREQUENT_REPLY_IDS, SELLER_CHAT_LANG, appendReply, bubbleSide, bubbleText, validateReplyBody } from "../../chat";
import { QuickReplies } from "../../QuickReplies";
import { actionBarPaddingBottom } from "../../motion";
import { useSellerAction } from "../../useSellerAction";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatMessageView[] };

/** Seller chat thread on mobile: Korean bubbles with an original-text toggle, frequent-reply chips above the composer. */
export default function SellerChatScreen() {
  const { t } = useT();
  const { token, me } = useSession();
  const { threadId = "" } = useLocalSearchParams<{ threadId: string }>();
  const [state, setState] = useState<State>({ status: "loading" });
  const [draft, setDraft] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [originals, setOriginals] = useState<ReadonlySet<string>>(new Set());
  const { busy, failed, run } = useSellerAction(() => undefined);
  const insets = useSafeAreaInsets();
  const strings = useSellerStrings();

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    listChatMessages(token, threadId, SELLER_CHAT_LANG)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, threadId]);

  const toggleOriginal = (id: string) =>
    setOriginals((prev) => {
      const next = new Set(prev);
      if (!next.delete(id)) next.add(id);
      return next;
    });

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

  if (state.status === "loading" || !strings) return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerChat.title")}</Txt>
      {/* Prototype s-admin-joined: a KOVIL admin in the thread is announced above the messages and labels each bubble. */}
      {state.items.some((m) => m.fromAdmin) ? <Badge label={t("sellerMode.chat.adminJoined")} /> : null}
      {state.items.length === 0 ? <Empty text={t("sellerChat.empty")} /> : null}
      {state.items.map((m) => {
        const showOriginal = originals.has(m.id);
        return (
          <View key={m.id} style={{ alignSelf: bubbleSide(m, me?.id ?? "") === "own" ? "flex-end" : "flex-start" }}>
            <GlassCard>
              {m.fromAdmin ? <Txt variant="caption" style={{ fontWeight: "700" }}>{t("sellerMode.chat.adminLabel")}</Txt> : null}
              <Txt>{bubbleText(m, showOriginal)}</Txt>
              {m.originalBody ? (
                <Button label={t(showOriginal ? "sellerChat.showTranslated" : "sellerChat.showOriginal")} kind="glass" onPress={() => toggleOriginal(m.id)} />
              ) : null}
            </GlassCard>
          </View>
        );
      })}
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: 8 }}>
        {FREQUENT_REPLY_IDS.map((id) => (
          <Chip key={id} label={t(`sellerChat.chip.${id}`)} onPress={() => setDraft((d) => appendReply(d, t(`sellerChat.reply.${id}`)))} />
        ))}
      </View>
      <QuickReplies draft={draft} onPick={setDraft} />
      <Field label={t("sellerChat.composeLabel")} value={draft} multiline maxLength={2000}
        error={error ? t(error) : undefined} onChangeText={setDraft} />
      <View style={{ gap: space.sm, paddingBottom: actionBarPaddingBottom(0, insets.bottom) }}>
        <Button label={t("sellerChat.send")} busy={busy} onPress={send} />
        {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
      </View>
    </Screen>
  );
}
