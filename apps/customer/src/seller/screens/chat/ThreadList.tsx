import { Button, Empty, Failed, GlassCard, ListSkeleton, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { listChatThreads, type ChatThreadView } from "../../../api/sellerChat";
import { DEMO, USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatThreadView[] };

/** Seller chat inbox: one card per buyer thread, opening the thread screen (prototype s-today chat nav). */
export default function SellerChatListScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listChatThreads(token, locale)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, locale]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerChat.listTitle")}</Txt>
      {state.items.length === 0 ? <Empty text={t("sellerChat.listEmpty")} /> : null}
      {state.items.map((thread) => (
        <GlassCard key={thread.id}>
          <Txt variant="bodyLg">{thread.counterpartName ?? ""}</Txt>
          {thread.lastMessage ? <Txt variant="caption" dim>{thread.lastMessage}</Txt> : null}
          {thread.unreadCount > 0 ? <Txt variant="caption">{t("sellerChat.unread", { count: thread.unreadCount })}</Txt> : null}
          <Button label={t("sellerChat.open")} kind="glass" onPress={() => router.push(`/(seller)/chat/${encodeURIComponent(thread.id)}`)} />
        </GlassCard>
      ))}
    </Screen>
  );
}
