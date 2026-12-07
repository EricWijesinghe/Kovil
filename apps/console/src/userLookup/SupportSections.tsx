import type { ReactNode } from "react";
import { t } from "../i18n/useT";
import type { SanctionView } from "../api/trust";
import type { LookupConsent, LookupOrder, LookupTicket } from "../api/userLookup";
import { Badge, Muted } from "../ui/primitives";

interface Props {
  orders: LookupOrder[];
  tickets: LookupTicket[];
  sanctions: SanctionView[];
  consents: LookupConsent[];
}

/** Read-only support context. Order and ticket ids are shown in short form only. */
export function SupportSections({ orders, tickets, sanctions, consents }: Props) {
  return (
    <div className="grid gap-4 md:grid-cols-2">
      <Section title={t("lookup.orders")} empty={orders.length === 0}>
        {orders.map((o) => (
          <li key={o.id} className="flex justify-between gap-2 text-sm tabular-nums">
            <span>{o.id.slice(0, 8)} · {o.status}</span>
            <span>{o.totalKrw.toLocaleString()} · {o.placedAt.slice(0, 10)}</span>
          </li>
        ))}
      </Section>
      <Section title={t("lookup.tickets")} empty={tickets.length === 0}>
        {tickets.map((k) => (
          <li key={k.id} className="flex justify-between gap-2 text-sm">
            <span>{k.subject}</span>
            <Badge label={k.status} />
          </li>
        ))}
      </Section>
      <Section title={t("lookup.sanctions")} empty={sanctions.length === 0}>
        {sanctions.map((s) => (
          <li key={s.id} className="flex justify-between gap-2 text-sm">
            <span>{t(`trust.sanctionType.${s.type}`)} · {s.reason}</span>
            <Badge label={t(`trust.sanctionStatus.${s.status}`)} />
          </li>
        ))}
      </Section>
      <Section title={t("lookup.consents")} empty={consents.length === 0}>
        {consents.map((c) => (
          <li key={c.purpose} className="flex justify-between gap-2 text-sm">
            <span>{c.purpose}</span>
            <Badge label={c.granted ? t("lookup.granted") : t("lookup.withdrawn")} tone={c.granted ? "success" : "neutral"} />
          </li>
        ))}
      </Section>
    </div>
  );
}

function Section({ title, empty, children }: { title: string; empty: boolean; children: ReactNode }) {
  return (
    <section className="flex flex-col gap-2">
      <h3 className="text-sm font-semibold">{title}</h3>
      {empty ? <Muted>{t("lookup.none")}</Muted> : <ul className="flex flex-col gap-1">{children}</ul>}
    </section>
  );
}
