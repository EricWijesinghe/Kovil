import { Empty, Failed, GlassCard, ListSkeleton, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useCallback, useEffect, useMemo, useState } from "react";
import { StyleSheet, View } from "react-native";
import { listChatThreads, type ChatThreadView } from "../../../src/api/sellerChat";
import { counterpartInitial, isEscalated } from "../../../src/chat/buyerChat";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { GuestGate } from "../../../src/auth/GuestGate";

type ListState = { status: "loading" } | { status: "error" } | { status: "ready"; items: ChatThreadView[] };
type Filter = "all" | "questions" | "orderIssues";
const FILTERS: readonly Filter[] = ["all", "questions", "orderIssues"];

/** Buyer chat list: seller initial, newest translated message, time, unread dot; escalated threads say Kovil is contacting. */
export default function BuyerChatListScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const lang = locale === "ko" ? "ko" : "en";
  const [state, setState] = useState<ListState>({ status: "loading" });
  const [filter, setFilter] = useState<Filter>("all");

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    listChatThreads(token, lang)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  }, [token, lang]);
  useEffect(load, [load]);

  const visible = useMemo(() => {
    if (state.status !== "ready") return [];
    if (filter === "questions") return state.items.filter((th) => th.orderId === null);
    if (filter === "orderIssues") return state.items.filter((th) => th.orderId !== null);
    return state.items;
  }, [state, filter]);

  if (!token) return <GuestGate text={t("chat.guest.body")} signInLabel={t("auth.signIn")} />;
  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("chat.title")}</Txt>
      <View style={styles.chips} accessibilityRole="radiogroup">
        {FILTERS.map((f) => (
          <Press key={f} onPress={() => setFilter(f)} accessibilityRole="radio" accessibilityState={{ selected: filter === f }}
            style={[styles.chip, filter === f ? styles.chipOn : null]}>
            <Txt variant="caption" style={filter === f ? styles.chipOnText : undefined}>{t(`chat.filter.${f}`)}</Txt>
          </Press>
        ))}
      </View>
      {visible.length === 0 ? (
        <Empty text={t("chat.empty.title")} />
      ) : (
        visible.map((th) => (
          <Press key={th.id} accessibilityRole="button" onPress={() => router.push(`/(shop)/chat/${th.id}` as never)}>
            <GlassCard>
              <View style={styles.row}>
                <View style={styles.avatar}><Txt variant="caption">{counterpartInitial(th.counterpartName ?? "")}</Txt></View>
                <View style={styles.body}>
                  <Txt>{th.counterpartName ?? t("chat.title")}</Txt>
                  <Txt variant="caption" dim numberOfLines={1}>
                    {isEscalated(th) ? t("buyerChat.escalatedPreview") : (th.lastMessage ?? t("chat.empty.title"))}
                  </Txt>
                </View>
                <View style={styles.meta}>
                  {th.lastMessageAt ? <Txt variant="caption" dim>{new Date(th.lastMessageAt).toLocaleDateString(lang)}</Txt> : null}
                  {th.unreadCount > 0 ? <View style={styles.dot} accessibilityLabel={t("chat.unread")} /> : null}
                </View>
                <Ionicons name="chevron-forward" size={18} color={color.textFaint} />
              </View>
            </GlassCard>
          </Press>
        ))
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  chips: { flexDirection: "row", gap: space.sm, flexWrap: "wrap" },
  chip: { paddingVertical: space.xs, paddingHorizontal: space.md, borderRadius: 999, backgroundColor: color.surface.calm.bg },
  chipOn: { backgroundColor: color.action.bg },
  chipOnText: { color: color.action.onBg },
  row: { flexDirection: "row", alignItems: "center", gap: space.md },
  avatar: { width: 40, height: 40, borderRadius: 20, alignItems: "center", justifyContent: "center", backgroundColor: color.surface.calm.bg },
  body: { flex: 1, gap: space.xs },
  meta: { alignItems: "flex-end", gap: space.xs },
  dot: { width: 8, height: 8, borderRadius: 4, backgroundColor: color.brand.bg },
});
