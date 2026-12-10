import { Empty, Failed, GlassCard, ListSkeleton, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { Pressable } from "react-native";
import { useEffect, useState } from "react";
import { listChatThreads, type ChatThreadView } from "../../../api/sellerChat";
import { DEMO, USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useSellerStrings } from "../../sellerStrings";
import { SELLER_CHAT_LANG } from "../../chat";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatThreadView[] };

/** Seller inbox: every buyer thread, newest first, with the unread count (S-25 entry point). */
export default function SellerChatThreadsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  const strings = useSellerStrings();

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listChatThreads(token, SELLER_CHAT_LANG)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading" || !strings) return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerChat.threads")}</Txt>
      {state.items.length === 0 ? <Empty text={t("sellerChat.threadsEmpty")} /> : null}
      {state.items.map((thread) => (
        <Pressable key={thread.id} accessibilityRole="button" onPress={() => router.push({ pathname: "/(seller)/chat/[threadId]", params: { threadId: thread.id } })}>
          <GlassCard>
            <Txt>{thread.counterpartName ?? t("sellerChat.unknownBuyer")}</Txt>
            <Txt variant="caption">{thread.lastMessage ?? t("sellerChat.threadEmpty")}</Txt>
            {thread.unreadCount > 0 ? <Txt variant="caption">{t("sellerChat.unread", { count: thread.unreadCount })}</Txt> : null}
          </GlassCard>
        </Pressable>
      ))}
    </Screen>
  );
}
