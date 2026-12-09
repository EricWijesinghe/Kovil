import { Button, Empty, Failed, Glass, ListSkeleton, Press, Screen, Txt, color, radius, space } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { listChatThreads, type ChatThreadView } from "../../../src/api/sellerChat";
import { avatarLetter, threadTitle } from "../../../src/chat/chatModel";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatThreadView[] };

/** Buyer chat list (C-31): shop initial, last message in the reader's language, time, unread dot. Guests are asked to sign in. */
export default function ChatListScreen() {
  const { t, locale } = useT();
  const { token, me } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    listChatThreads(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (!me) {
    return (
      <Screen>
        <Txt variant="title">{t("chat.title")}</Txt>
        <Empty icon="chat" text={t("chat.signIn")} />
        <Button label={t("chat.signIn")} onPress={() => router.push("/(auth)/sign-in")} />
      </Screen>
    );
  }
  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("chat.loadError")} retryLabel={t("chat.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("chat.title")}</Txt>
      {state.items.length === 0 ? (
        <>
          <Empty icon="chat" text={t("chat.empty")} />
          <Button label={t("chat.browse")} onPress={() => router.navigate("/(shop)/(tabs)/browse")} />
        </>
      ) : null}
      {state.items.map((thread) => (
        <Press key={thread.id} onPress={() => router.push(`/(shop)/chat/${thread.id}`)} accessibilityRole="button">
          <Glass radius={radius.lg} style={styles.row}>
            <View style={styles.avatar}><Txt variant="bodyLg" style={styles.avatarText}>{avatarLetter(threadTitle(thread, t("chat.sellerFallback")))}</Txt></View>
            <View style={styles.body}>
              <Txt numberOfLines={1}>{threadTitle(thread, t("chat.sellerFallback"))}</Txt>
              <Txt variant="caption" dim numberOfLines={1}>{thread.lastMessage ?? t("chat.noMessages")}</Txt>
            </View>
            <View style={styles.meta}>
              {thread.lastMessageAt ? <Txt variant="caption" faint>{formatTime(thread.lastMessageAt, locale)}</Txt> : null}
              {thread.unreadCount > 0 ? <View style={styles.dot} accessibilityLabel={t("chat.unread", { count: thread.unreadCount })} /> : null}
            </View>
          </Glass>
        </Press>
      ))}
    </Screen>
  );
}

function formatTime(iso: string, locale: string): string {
  return new Intl.DateTimeFormat(locale, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" }).format(new Date(iso));
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "center", gap: space.md, padding: space.md },
  avatar: { width: 44, height: 44, borderRadius: 22, backgroundColor: color.trust.bg, alignItems: "center", justifyContent: "center" },
  avatarText: { color: color.trust.onBg, fontWeight: "700" },
  body: { flex: 1, gap: space.xs },
  meta: { alignItems: "flex-end", gap: space.xs },
  dot: { width: 8, height: 8, borderRadius: 4, backgroundColor: color.brand.bg },
});
