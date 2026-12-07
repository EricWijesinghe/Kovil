import { Badge, Empty, Failed, GlassCard, Press, Screen, Txt, space, ListSkeleton } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import type { ReturnView } from "../../../src/api/returns";
import { USE_MOCK } from "../../../src/api/config";
import { loadMyReturns } from "../../../src/returns/loadMyReturns";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ReturnView[] };

/** My return and exchange requests, newest first (FR-CUS return tracking). */
export default function MyReturnsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    loadMyReturns(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("returns.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("returns.title")}</Txt>
      {state.items.length === 0 ? <Empty text={t("returns.empty")} /> : null}
      {state.items.map((r) => (
        <Press key={r.id} accessibilityRole="button" accessibilityLabel={t("returns.openDetail", { kind: t(`returns.kind.${r.kind}`) })}
          onPress={() => router.push({ pathname: "/(shop)/returns/[id]", params: { id: r.id } })}>
          <GlassCard>
            <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginBottom: space.xs }}>
              <Txt>{t(`returns.kind.${r.kind}`)}</Txt>
              <Badge label={t(`returns.status.${r.status}`)} />
            </View>
            <Txt variant="caption" dim>{r.requestedAt.slice(0, 10)} · {t(`returns.reason.${r.reasonCode}`)}</Txt>
          </GlassCard>
        </Press>
      ))}
    </Screen>
  );
}
