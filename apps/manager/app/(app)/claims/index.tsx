import { useQuery } from "@tanstack/react-query";
import { router } from "expo-router";
import { useT } from "../../../src/i18n";
import { groupDigits } from "../../../src/i18n/translate";
import { qk } from "../../../src/queryKeys";
import { kstStamp, oldestFirst } from "../../../src/rules/time";
import { csApi } from "../../../src/services";
import { SectionScreen } from "../../../src/ui/Gate";
import { Row } from "../../../src/ui/Kit";
import { Empty, QueryView } from "../../../src/ui/States";

/** A-16 help-request claims: seller refused, buyer asked KOVIL to step in. Oldest request first. */
export default function HelpClaims() {
  const { t } = useT();
  const q = useQuery({ queryKey: qk.claims, queryFn: csApi.helpClaims });
  return (
    <SectionScreen
      section="claims"
      title={t("sec.claims")}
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
              {oldestFirst(rows, (c) => c.helpRequestedAt ?? c.requestedAt).map((c) => (
                <Row
                  key={c.id}
                  testID={`claim-${c.id}`}
                  title={`${t(`claim.kind.${c.kind}`)} · ${c.reasonCode}`}
                  onPress={() => router.push(`/claims/${encodeURIComponent(c.id)}` as never)}
                  sub={[
                    c.rejectReason ? t("claim.sellerRejected", { reason: c.rejectReason }) : null,
                    [
                      c.refundAmountKrw === null
                        ? null
                        : t("c.krw", { amount: groupDigits(c.refundAmountKrw) }),
                      c.helpEscalationDueAt
                        ? t("claim.due", { time: kstStamp(c.helpEscalationDueAt) })
                        : null,
                    ]
                      .filter(Boolean)
                      .join(" · "),
                  ]}
                />
              ))}
            </>
          )
        }
      </QueryView>
    </SectionScreen>
  );
}
