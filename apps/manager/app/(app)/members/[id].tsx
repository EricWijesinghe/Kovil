import { space, Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { router, useFocusEffect, useLocalSearchParams } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { AppState } from "react-native";
import type { RevealedContact, SupportUserView } from "../../../src/api/content";
import { canRevealPii } from "../../../src/auth/policy";
import { useMe } from "../../../src/auth/SessionProvider";
import { stepUpHeaders } from "../../../src/auth/stepUp";
import { useT } from "../../../src/i18n";
import { groupDigits } from "../../../src/i18n/translate";
import { qk } from "../../../src/queryKeys";
import { kstStamp } from "../../../src/rules/time";
import { contentApi, stepUp } from "../../../src/services";
import { REVEAL_NOTE_MAX, revealReason } from "../../../src/rules/forms";
import { ConfirmSheet } from "../../../src/ui/ConfirmSheet";
import { SectionScreen } from "../../../src/ui/Gate";
import { AButton, Panel, Row, SectionTitle } from "../../../src/ui/Kit";
import { QueryView } from "../../../src/ui/States";

type RevealReason = "delivery" | "payment" | "legal" | "other";

/** a-members (A-22): masked by default; revealing needs a reason, is logged, and may ask for step-up. */
export default function Member() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const q = useQuery({ queryKey: qk.member(id), queryFn: () => contentApi.supportView(id) });
  return (
    <SectionScreen
      section="userLookup"
      title={t("sec.userLookup")}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      <QueryView q={q}>{(u) => <MemberView u={u} />}</QueryView>
    </SectionScreen>
  );
}

const REVEAL_VISIBLE_MS = 60_000;

/**
 * Revealed contact lives in component state only (never in the query cache) and is dropped after a minute, when the
 * screen loses focus and when the app leaves the foreground (so it is not in the app-switcher snapshot).
 */
function useRevealed<T>(): [T | null, (value: T) => void] {
  const [value, setValue] = useState<T | null>(null);
  useFocusEffect(useCallback(() => () => setValue(null), []));
  useEffect(() => {
    const sub = AppState.addEventListener("change", (s) => {
      if (s !== "active") setValue(null);
    });
    return () => sub.remove();
  }, []);
  useEffect(() => {
    if (value === null) return undefined;
    const timer = setTimeout(() => setValue(null), REVEAL_VISIBLE_MS);
    return () => clearTimeout(timer);
  }, [value]);
  return [value, setValue];
}

function MemberView({ u }: { u: SupportUserView }) {
  const { t, code } = useT();
  const me = useMe();
  const [asking, setAsking] = useState(false);
  const [contact, setContact] = useRevealed<RevealedContact>();
  const reasons: { key: RevealReason; label: string }[] = (
    ["delivery", "payment", "legal", "other"] as const
  ).map((k) => ({ key: k, label: t(`member.revealReason.${k}`) }));
  return (
    <>
      <Panel>
        <Txt variant="title">{u.displayName}</Txt>
        <Txt variant="caption" dim>{`${u.id} · ${u.status} · ${u.roles.join(", ")}`}</Txt>
        <SectionTitle>{t("member.contact")}</SectionTitle>
        <Txt>{contact?.email ?? u.emailMasked ?? "-"}</Txt>
        <Txt>{contact?.phone ?? u.phoneMasked ?? "-"}</Txt>
        {contact === null && canRevealPii(me.role) ? (
          <AButton kind="o" small label={t("member.reveal")} onPress={() => setAsking(true)} />
        ) : null}
      </Panel>
      <AButton
        kind="o"
        label={t("member.points")}
        onPress={() => router.push({ pathname: "/points", params: { member: u.id } } as never)}
      />
      <SectionTitle>{t("member.recentOrders")}</SectionTitle>
      {u.orders.map((o) => (
        <Row
          key={o.id}
          title={`${code("order.status.", o.status)} · ${t("c.krw", { amount: groupDigits(o.totalKrw) })}`}
          sub={[kstStamp(o.placedAt)]}
          onPress={() => router.push(`/orders/${encodeURIComponent(o.id)}` as never)}
        />
      ))}
      {u.sanctions.length > 0 ? <SectionTitle>{t("member.sanctions")}</SectionTitle> : null}
      {u.sanctions.map((s) => (
        <Row key={s.id} title={`${s.type} · ${s.status}`} sub={[s.reason, kstStamp(s.issuedAt)]} />
      ))}
      <ConfirmSheet<RevealReason>
        visible={asking}
        title={t("member.revealTitle")}
        confirmLabel={t("member.reveal")}
        options={reasons}
        textOptional
        maxReason={REVEAL_NOTE_MAX}
        warn={t("member.revealHint")}
        onClose={() => setAsking(false)}
        valid={({ choice, text }) => choice !== "other" || text.trim().length > 0}
        textLabel={t("c.reasonRequired")}
        onConfirm={async ({ choice, text }) => {
          const reason = revealReason(reasons.find((r) => r.key === choice)?.label ?? "", text);
          setContact(await stepUp((token) => contentApi.revealContact(u.id, reason, stepUpHeaders(token))));
        }}
      />
      <Txt variant="caption" dim style={{ marginTop: space.md }}>
        {t("auth.audit")}
      </Txt>
    </>
  );
}
