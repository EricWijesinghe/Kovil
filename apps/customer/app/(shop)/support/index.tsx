import { Badge, Button, Empty, Failed, GlassCard, Press, Screen, Txt, space, ListSkeleton } from "@kovil/ui";
import { router } from "expo-router";
import { useEffect, useState } from "react";
import { View } from "react-native";
import { useT } from "../../../src/i18n";
import { FAQ_IDS } from "../../../src/support/faq";
import { customerCenterContact } from "../../../src/support/customerCenter";
import { listTickets, type TicketSummary } from "../../../src/support/supportApi";
import { statusKey } from "../../../src/support/supportModel";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: TicketSummary[] };

/** Help center (FAQ) and the customer's own support tickets (FR-CUS-024). */
export default function SupportHomeScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    setState({ status: "loading" });
    listTickets(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  const contact = customerCenterContact({
    email: process.env.EXPO_PUBLIC_CS_EMAIL,
    phone: process.env.EXPO_PUBLIC_CS_PHONE,
  });
  const hasContact = contact.email !== undefined || contact.phone !== undefined;

  return (
    <Screen>
      <Txt variant="title">{t("support.helpTitle")}</Txt>
      {FAQ_IDS.map((id) => (
        <GlassCard key={id}>
          <Txt>{t(`support.faq.${id}.q`)}</Txt>
          <Txt variant="caption" dim>{t(`support.faq.${id}.a`)}</Txt>
        </GlassCard>
      ))}
      <GlassCard>
        <Txt>{t("support.sellerSilent.q")}</Txt>
        <Txt variant="caption" dim>{t("support.sellerSilent.a")}</Txt>
        <Button label={t("support.sellerSilent.action")} kind="glass" onPress={() => router.push("/(shop)/orders")} />
      </GlassCard>
      <Button label={t("support.openNew")} onPress={() => router.push("/(shop)/support/new")} />
      <Button label={t("notices.title")} kind="glass" onPress={() => router.push("/(shop)/notices")} />
      {hasContact ? (
        <GlassCard>
          <Txt>{t("support.contact.title")}</Txt>
          {contact.email ? <Txt variant="caption" dim>{t("support.contact.email", { value: contact.email })}</Txt> : null}
          {contact.phone ? <Txt variant="caption" dim>{t("support.contact.phone", { value: contact.phone })}</Txt> : null}
        </GlassCard>
      ) : null}
      <Txt variant="title">{t("support.myTickets")}</Txt>
      {state.status === "loading" ? <ListSkeleton /> : null}
      {state.status === "error" ? (
        <Failed text={t("support.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} />
      ) : null}
      {state.status === "ready" && state.items.length === 0 ? <Empty text={t("support.empty")} /> : null}
      {state.status === "ready"
        ? state.items.map((ticket) => (
            <Press
              key={ticket.id}
              accessibilityRole="button"
              accessibilityLabel={t("support.openTicket", { subject: ticket.subject })}
              onPress={() => router.push({ pathname: "/(shop)/support/[id]", params: { id: ticket.id } })}
            >
              <GlassCard>
                <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginBottom: space.xs }}>
                  <Txt>{ticket.subject}</Txt>
                  <Badge label={t(statusKey(ticket.status))} />
                </View>
                <Txt variant="caption" dim>{ticket.createdAt.slice(0, 10)} · {t(`support.category.${ticket.category}`)}</Txt>
              </GlassCard>
            </Press>
          ))
        : null}
    </Screen>
  );
}
