import { Button, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { getNotice, type NoticeSummary } from "../../../src/api/notices";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; notice: NoticeSummary };

/** One notice: title, date, and the Korean body as published. */
export default function NoticeDetailScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { id } = useLocalSearchParams<{ id: string }>();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    getNotice(token, id)
      .then((notice) => setState({ status: "ready", notice }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, id]);

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <>
          <Txt dim>{t("notices.error")}</Txt>
          <Button label={t("c.retry")} onPress={load} />
        </>
      ) : null}
      {state.status === "ready" ? (
        <>
          <Txt variant="title">{state.notice.title}</Txt>
          <Txt variant="caption" dim>{state.notice.createdAt.slice(0, 10)}</Txt>
          <Txt style={{ marginTop: space.md }}>{state.notice.body}</Txt>
        </>
      ) : null}
    </Screen>
  );
}
