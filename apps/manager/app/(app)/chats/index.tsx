import { Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { router } from "expo-router";
import { useT } from "../../../src/i18n";
import { qk } from "../../../src/queryKeys";
import { hoursSince, kstStamp, oldestFirst } from "../../../src/rules/time";
import { csApi } from "../../../src/services";
import { SectionScreen } from "../../../src/ui/Gate";
import { Row } from "../../../src/ui/Kit";
import { admin } from "../../../src/ui/palette";
import { Empty, QueryView } from "../../../src/ui/States";

/** a-chats: threads past the 24 business-hour seller reply deadline (A-15), longest breach first. */
export default function ChatEscalations() {
  const { t } = useT();
  const q = useQuery({ queryKey: qk.escalations, queryFn: csApi.escalations, refetchInterval: 60_000 });
  const now = Date.now();
  return (
    <SectionScreen
      section="chatEscalations"
      title={t("sec.chatEscalations")}
      padded={false}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      <QueryView q={q}>
        {(rows) =>
          rows.length === 0 ? (
            <Empty />
          ) : (
            <>
              {oldestFirst(rows, (r) => r.delayedAt).map((r) => (
                <Row
                  key={r.threadId}
                  testID={`chat-${r.threadId}`}
                  title={t("chat.buyerSeller", { buyer: r.buyerId, seller: r.sellerId })}
                  sub={[kstStamp(r.lastMessageAt ?? r.delayedAt)]}
                  trailing={
                    <Txt variant="caption" tone={admin.amberFigure} style={{ fontWeight: "700" }}>
                      {t("chat.breach", { h: hoursSince(r.delayedAt, now) })}
                    </Txt>
                  }
                  onPress={() => router.push(`/chats/${encodeURIComponent(r.threadId)}` as never)}
                />
              ))}
            </>
          )
        }
      </QueryView>
    </SectionScreen>
  );
}
