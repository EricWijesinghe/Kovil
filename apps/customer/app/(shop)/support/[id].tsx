import { Badge, Button, Failed, Field, GlassCard, Loading, Screen, Txt, space } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { AccessibilityInfo, View } from "react-native";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { getTicket, replyTicket, type TicketDetail } from "../../../src/support/supportApi";
import { BODY_MAX, canReply, statusKey } from "../../../src/support/supportModel";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; detail: TicketDetail };

/** One ticket thread: staff and customer messages in order, with a reply box when still open. */
export default function TicketThreadScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { id } = useLocalSearchParams<{ id: string }>();
  const [state, setState] = useState<State>({ status: "loading" });
  const [reply, setReply] = useState("");
  const [busy, setBusy] = useState(false);

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    getTicket(token, id)
      .then((detail) => setState({ status: "ready", detail }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, id]);

  const send = () => {
    if (!token || busy || reply.trim().length === 0) return;
    setBusy(true);
    replyTicket(token, id, reply.trim())
      .then(() => {
        setReply("");
        AccessibilityInfo.announceForAccessibility(t("support.replySent"));
        load();
      })
      .catch(() => setState({ status: "error" }))
      .finally(() => setBusy(false));
  };

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") {
    return <Screen><Failed text={t("support.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  }
  const { ticket, messages } = state.detail;
  return (
    <Screen>
      <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
        <Txt variant="title">{ticket.subject}</Txt>
        <Badge label={t(statusKey(ticket.status))} />
      </View>
      <Txt variant="caption" dim>{t("support.dueBy", { date: ticket.resolutionDueAt.slice(0, 10) })}</Txt>
      {messages.map((m) => (
        <GlassCard key={m.id}>
          <Txt variant="caption" dim>{t(`support.author.${m.authorSide}`)} · {m.createdAt.slice(0, 16)}</Txt>
          <Txt>{m.body}</Txt>
        </GlassCard>
      ))}
      {canReply(ticket.status) ? (
        <View style={{ gap: space.sm }}>
          <Field label={t("support.replyLabel")} value={reply} onChangeText={setReply} multiline maxLength={BODY_MAX} />
          <Button label={t("support.reply")} onPress={send} disabled={busy || reply.trim().length === 0} busy={busy} />
        </View>
      ) : (
        <Txt variant="caption" dim>{t("support.closedNotice")}</Txt>
      )}
    </Screen>
  );
}
