import { space, Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { useLocalSearchParams } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import type { MemberPoints } from "../../src/api/content";
import { canAdjustPoints } from "../../src/auth/policy";
import { useMe } from "../../src/auth/SessionProvider";
import { useAction } from "../../src/hooks";
import { useT } from "../../src/i18n";
import { groupDigits } from "../../src/i18n/translate";
import { qk } from "../../src/queryKeys";
import { parsePositiveInt, POINTS_REASON_MAX } from "../../src/rules/forms";
import { kstStamp } from "../../src/rules/time";
import { contentApi } from "../../src/services";
import { ConfirmSheet } from "../../src/ui/ConfirmSheet";
import { SectionScreen } from "../../src/ui/Gate";
import { Input } from "../../src/ui/Input";
import { KpiCard } from "../../src/ui/KpiCard";
import { AButton, Panel, Row, SectionTitle } from "../../src/ui/Kit";
import { QueryView } from "../../src/ui/States";

/** a-points (A-12/A-13): totals, one member's history, manual grant and reclaim with a reason. Policy edits stay on the PC console. */
export default function Points() {
  const { t } = useT();
  const params = useLocalSearchParams<{ member?: string }>();
  const [draft, setDraft] = useState(params.member ?? "");
  const [member, setMember] = useState(params.member ?? "");
  const totals = useQuery({ queryKey: qk.pointsTotals, queryFn: contentApi.pointsTotals });
  return (
    <SectionScreen
      section="points"
      title={t("sec.points")}
      onRefresh={() => void totals.refetch()}
      refreshing={totals.isRefetching}
    >
      <QueryView q={totals}>
        {(s) => (
          <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
            <KpiCard label={t("points.issued")} value={t("points.value", { n: groupDigits(s.issued) })} />
            <KpiCard label={t("points.used")} value={t("points.value", { n: groupDigits(s.used) })} />
            <KpiCard
              label={t("points.expired")}
              value={t("points.value", { n: groupDigits(s.expired + s.reclaimed) })}
            />
          </View>
        )}
      </QueryView>
      <Txt variant="caption" dim>
        {t("points.policyWeb")}
      </Txt>
      <View style={{ flexDirection: "row", gap: space.sm, alignItems: "flex-end" }}>
        <View style={{ flex: 1 }}>
          <Input
            placeholder={t("points.memberPlaceholder")}
            value={draft}
            onChangeText={setDraft}
            autoCapitalize="none"
          />
        </View>
        <AButton
          kind="o"
          label={t("order.search")}
          disabled={draft.trim() === ""}
          onPress={() => setMember(draft.trim())}
        />
      </View>
      {member ? <Member id={member} /> : null}
    </SectionScreen>
  );
}

function Member({ id }: { id: string }) {
  const q = useQuery({ queryKey: qk.memberPoints(id), queryFn: () => contentApi.memberPoints(id) });
  return <QueryView q={q}>{(m) => <MemberView m={m} />}</QueryView>;
}

function MemberView({ m }: { m: MemberPoints }) {
  const { t } = useT();
  const me = useMe();
  const [mode, setMode] = useState<"grant" | "reclaim" | null>(null);
  const [amount, setAmount] = useState("");
  const refresh = [qk.memberPoints(m.memberId), qk.pointsTotals];
  const grant = useAction(contentApi.grantPoints, refresh);
  const reclaim = useAction(contentApi.reclaimPoints, refresh);
  const close = () => {
    setMode(null);
    setAmount("");
  };
  return (
    <>
      <Panel>
        <Txt variant="title">{`${m.memberId} · ${m.tier}`}</Txt>
        <Txt style={{ fontWeight: "800" }}>{t("points.balance", { n: groupDigits(m.balance) })}</Txt>
        {canAdjustPoints(me.role) ? (
          <View style={{ flexDirection: "row", gap: space.sm }}>
            <View style={{ flex: 1 }}>
              <AButton kind="o" small label={t("points.grant")} onPress={() => setMode("grant")} />
            </View>
            <View style={{ flex: 1 }}>
              <AButton kind="redO" small label={t("points.reclaim")} onPress={() => setMode("reclaim")} />
            </View>
          </View>
        ) : null}
      </Panel>
      <SectionTitle>{t("member.points")}</SectionTitle>
      {[
        ...m.adjustments.map((a) => ({
          id: a.id,
          label: `${a.direction === "GRANT" ? "+" : "-"}${groupDigits(a.points)}P · ${a.reason}`,
          at: a.createdAt,
        })),
        ...m.history.map((h) => ({
          id: h.id,
          label: `${h.points > 0 ? "+" : ""}${groupDigits(h.points)}P · ${h.kind}`,
          at: h.createdAt,
        })),
      ]
        .sort((a, b) => b.at.localeCompare(a.at))
        .map((e) => (
          <Row key={e.id} title={e.label} sub={[kstStamp(e.at)]} />
        ))}
      <ConfirmSheet
        visible={mode !== null}
        danger={mode === "reclaim"}
        title={t(mode === "reclaim" ? "points.reclaim" : "points.grant")}
        confirmLabel={t(mode === "reclaim" ? "points.reclaim" : "points.grant")}
        onClose={close}
        maxReason={POINTS_REASON_MAX}
        valid={() => parsePositiveInt(amount) !== null}
        onConfirm={async ({ text }) => {
          const points = parsePositiveInt(amount);
          if (points === null) return;
          await (mode === "reclaim" ? reclaim : grant).mutateAsync([m.memberId, points, text.trim()]);
          setAmount("");
        }}
      >
        <Input label={t("points.amount")} value={amount} onChangeText={setAmount} keyboardType="number-pad" />
      </ConfirmSheet>
    </>
  );
}
