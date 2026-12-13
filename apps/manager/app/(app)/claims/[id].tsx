import { Txt } from "@kovil/ui";
import { useQuery } from "@tanstack/react-query";
import { useLocalSearchParams } from "expo-router";
import { useState } from "react";
import type { ReturnClaim } from "../../../src/api/cs";
import { useAction } from "../../../src/hooks";
import { useT } from "../../../src/i18n";
import { groupDigits } from "../../../src/i18n/translate";
import { qk } from "../../../src/queryKeys";
import { parsePositiveInt, validRefund } from "../../../src/rules/forms";
import { kstStamp } from "../../../src/rules/time";
import { csApi } from "../../../src/services";
import { ChatLog } from "../../../src/screens/ChatLog";
import { ConfirmSheet } from "../../../src/ui/ConfirmSheet";
import { SectionScreen } from "../../../src/ui/Gate";
import { Input } from "../../../src/ui/Input";
import { AButton, Panel, SectionTitle, Warn } from "../../../src/ui/Kit";
import { QueryView } from "../../../src/ui/States";

/** a-claim: questionnaire summary, chat history with originals, and the discretionary refund request (finance approves). */
export default function ClaimDetail() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const q = useQuery({ queryKey: qk.claim(id), queryFn: () => csApi.claim(id) });
  return (
    <SectionScreen
      section="claims"
      title={t("sec.claims")}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      <QueryView q={q}>{(c) => <Claim c={c} />}</QueryView>
    </SectionScreen>
  );
}

function Claim({ c }: { c: ReturnClaim }) {
  const { t, locale } = useT();
  const [asking, setAsking] = useState(false);
  const [amount, setAmount] = useState(c.refundAmountKrw === null ? "" : String(c.refundAmountKrw));
  const [sent, setSent] = useState(false);
  const chat = useQuery({
    queryKey: qk.orderChat(c.orderId, locale),
    queryFn: () => csApi.orderMessages(c.orderId, locale),
  });
  const request = useAction(csApi.requestDiscretionary, [qk.claims, qk.claim(c.id)]);
  return (
    <>
      <Panel>
        <Txt variant="title">{`${t(`claim.kind.${c.kind}`)} · ${c.reasonCode} · ${c.qty}`}</Txt>
        <Txt variant="caption" dim>
          {t("claim.order", { id: c.orderId.slice(0, 8) })} · {kstStamp(c.requestedAt)}
        </Txt>
        {c.refundAmountKrw !== null ? (
          <Txt>{t("c.krw", { amount: groupDigits(c.refundAmountKrw) })}</Txt>
        ) : null}
        {c.rejectReason ? <Txt>{t("claim.sellerRejected", { reason: c.rejectReason })}</Txt> : null}
        {c.helpEscalationDueAt ? (
          <Txt variant="caption" dim>
            {t("claim.due", { time: kstStamp(c.helpEscalationDueAt) })}
          </Txt>
        ) : null}
      </Panel>
      <SectionTitle>{t("claim.history")}</SectionTitle>
      <QueryView q={chat}>{(messages) => <ChatLog messages={messages} />}</QueryView>
      {sent ? (
        <Warn text={t("claim.refundSent")} />
      ) : (
        <AButton kind="red" label={t("claim.requestRefund")} onPress={() => setAsking(true)} />
      )}
      <Txt variant="caption" dim>
        {t("claim.refundHint")}
      </Txt>
      <ConfirmSheet
        visible={asking}
        danger
        title={t("claim.requestRefund")}
        confirmLabel={t("claim.requestRefund")}
        onClose={() => setAsking(false)}
        valid={({ text }) => validRefund(amount, text, c.refundAmountKrw)}
        onConfirm={async ({ text }) => {
          const value = parsePositiveInt(amount);
          if (value === null) return;
          await request.mutateAsync([c.id, value, text.trim()]);
          setSent(true);
        }}
      >
        <Input
          label={t("claim.refundAmount")}
          value={amount}
          onChangeText={setAmount}
          keyboardType="number-pad"
        />
        {c.refundAmountKrw !== null ? (
          <Txt variant="caption" dim>
            {t("claim.refundMax", { amount: groupDigits(c.refundAmountKrw) })}
          </Txt>
        ) : null}
      </ConfirmSheet>
    </>
  );
}
