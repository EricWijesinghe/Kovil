import { Button, Empty, Failed, Field, GlassCard, ListSkeleton, Screen, Txt, color, space } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listChatMessages, sendChatMessage, type ChatMessageView } from "../api/sellerChat";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatMessageView[] };

/** Buyer side of a buyer-seller thread: the claim summary sits at the top, replies follow. */
export function ChatThreadScreen() {
  const { t } = useT();
  const { token, me } = useSession();
  const { threadId = "" } = useLocalSearchParams<{ threadId: string }>();
  const [state, setState] = useState<State>({ status: "loading" });
  const [draft, setDraft] = useState("");
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    listChatMessages(token, threadId)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, threadId]);

  const send = () => {
    const body = draft.trim();
    if (!body || !token) return;
    setBusy(true);
    setFailed(false);
    sendChatMessage(token, threadId, body)
      .then((sent) => {
        setDraft("");
        setState((s) => (s.status === "ready" ? { status: "ready", items: [...s.items, sent] } : s));
      })
      .catch(() => setFailed(true))
      .finally(() => setBusy(false));
  };

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("returns.claim.chatTitle")}</Txt>
      {state.items.length === 0 ? <Empty text={t("returns.claim.chatEmpty")} /> : null}
      {state.items.map((m) => {
        const own = String(m.senderId) === String(me?.id);
        return (
          <View key={m.id} style={{ alignSelf: own ? "flex-end" : "flex-start", maxWidth: "85%" }}>
            <GlassCard>
              <Txt>{m.body}</Txt>
            </GlassCard>
          </View>
        );
      })}
      <Field label={t("returns.claim.chatCompose")} value={draft} multiline maxLength={2000} onChangeText={setDraft} />
      <View style={{ gap: space.sm }}>
        <Button label={t("returns.claim.chatSend")} busy={busy} onPress={send} />
        {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("returns.claim.chatFailed")}</Txt> : null}
      </View>
    </Screen>
  );
}
