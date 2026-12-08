import { Button, Empty, Failed, GlassCard, ListSkeleton, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { Redirect, router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { listChatThreads, type ChatThreadView } from "../../../src/api/buyerChat";
import { DEMO, USE_MOCK } from "../../../src/api/config";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatThreadView[] };

/** Buyer chat list (C-31): one row per seller thread, unread dot, newest first. Empty state invites browsing (C-31 empty). */
export default function BuyerChatListScreen() {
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
    listChatThreads(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (!token) return <Redirect href="/sign-in" />;
  return (
    <Screen>
      <Txt variant="title">{t("chat.title")}</Txt>
      {state.status === "loading" ? <ListSkeleton /> : null}
      {state.status === "error" ? <Failed text={t("chat.list.error")} retryLabel={t("c.retry")} onRetry={load} /> : null}
      {state.status === "ready" && state.items.length === 0 ? (
        <View style={{ gap: space.sm }}>
          <Empty text={t("chat.empty.title")} />
          <Txt dim>{t("chat.empty.body")}</Txt>
          <Button label={t("chat.empty.browse")} kind="glass" onPress={() => router.push("/")} />
        </View>
      ) : null}
      {state.status === "ready" ? state.items.map((thread) => (
        <Press key={thread.id} accessibilityRole="button" accessibilityLabel={t("chat.list.sellerThread")}
          onPress={() => router.push(`/chat/thread/${thread.id}`)}>
          <GlassCard>
            <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
              <Txt variant="body">{t("chat.list.sellerThread")}</Txt>
              <View style={{ flex: 1 }} />
              <Txt variant="caption" dim>{thread.lastMessageAt ? new Date(thread.lastMessageAt).toLocaleDateString(locale) : ""}</Txt>
              {thread.unreadCount > 0 ? (
                <View accessibilityLabel={t("chat.unread")} style={{ width: 8, height: 8, borderRadius: 4, backgroundColor: color.danger }} />
              ) : null}
              <Ionicons name="chevron-forward" size={18} color={color.textDim} />
            </View>
          </GlassCard>
        </Press>
      )) : null}
    </Screen>
  );
}
