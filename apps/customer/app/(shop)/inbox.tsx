import { Button, Empty, Failed, GlassCard, Press, Screen, Txt, color, ListSkeleton } from "@kovil/ui";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { FlatList } from "react-native";
import { useT } from "../../src/i18n";
import { useSession } from "../../src/session/SessionProvider";
import { useInbox } from "../../src/inbox/useInbox";
import { InboxRow } from "../../src/inbox/InboxList";
import { safeRoute, type InboxItem } from "../../src/inbox/inboxModel";

/** Customer inbox: order, Q&A and (consented) marketing items, newest first. */
export default function InboxScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload, loadMore, markRead, markAll } = useInbox(token);

  const open = (item: InboxItem) => {
    markRead(item.id);
    const route = safeRoute(item.deepLink);
    if (route) router.push(route as never);
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("inbox.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("inbox.title")}</Txt>
      <Button label={t("chat.title")} kind="glass" onPress={() => router.push("/chat")} />
      {state.status === "loading" ? <ListSkeleton /> : null}
      {state.status === "error" ? <Failed text={t("inbox.error")} retryLabel={t("c.retry")} onRetry={reload} /> : null}
      {state.status === "ready" && state.items.length === 0 ? <Empty text={t("inbox.empty")} /> : null}
      {state.status === "ready" && state.items.length > 0 ? (
        <>
          <Button label={t("inbox.markAll")} kind="glass" onPress={markAll} disabled={state.unreadCount === 0} />
          <GlassCard>
            <FlatList
              data={state.items}
              keyExtractor={(item) => item.id}
              renderItem={({ item }) => <InboxRow item={item} onOpen={open} />}
              onEndReached={loadMore}
              onEndReachedThreshold={0.4}
              accessibilityRole="list"
            />
          </GlassCard>
        </>
      ) : null}
    </Screen>
  );
}
