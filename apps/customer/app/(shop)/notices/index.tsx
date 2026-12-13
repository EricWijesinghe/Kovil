import { Button, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { listNotices, type NoticeSummary } from "../../../src/api/notices";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: NoticeSummary[] };

/** Staff notices for customers, newest first. */
export default function NoticeListScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listNotices(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("notices.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <View style={{ gap: space.sm }}>
          <Txt dim>{t("notices.error")}</Txt>
          <Button label={t("c.retry")} onPress={load} />
        </View>
      ) : null}
      {state.status === "ready" && state.items.length === 0 ? <Txt dim>{t("notices.empty")}</Txt> : null}
      {state.status === "ready"
        ? state.items.map((notice) => (
            <Press
              key={notice.id}
              accessibilityRole="button"
              accessibilityLabel={t("notices.open", { title: notice.title })}
              onPress={() => router.push({ pathname: "/(shop)/notices/[id]", params: { id: notice.id } })}
              style={{ borderBottomWidth: 1, borderBottomColor: color.line, paddingVertical: space.md, gap: space.xs }}
            >
              <Txt variant="bodyLg">{notice.title}</Txt>
              <Txt variant="caption" dim>{notice.createdAt.slice(0, 10)}</Txt>
            </Press>
          ))
        : null}
    </Screen>
  );
}
