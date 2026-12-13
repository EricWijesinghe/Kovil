import { space, Txt } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import type { SellerApplication } from "../../../src/api/ops";
import { useT } from "../../../src/i18n";
import { useAction } from "../../../src/hooks";
import { qk } from "../../../src/queryKeys";
import { docsProvided, docTone } from "../../../src/rules/kyc";
import { kstStamp } from "../../../src/rules/time";
import { opsApi } from "../../../src/services";
import { ConfirmSheet } from "../../../src/ui/ConfirmSheet";
import { SectionScreen } from "../../../src/ui/Gate";
import { AButton, Panel, Status } from "../../../src/ui/Kit";
import { Paged, usePaged } from "../../../src/ui/Paged";
import { ErrorBox } from "../../../src/ui/States";

type RejectReason = "missingDocs" | "nameMismatch" | "prohibited" | "other";
const OPEN = new Set(["REQUESTED", "VERIFYING"]);

/** A-02 입점 심사: KYC summary and documents, approve or reject with a reason the seller sees verbatim. */
export default function SellerApplications() {
  const { t } = useT();
  const q = usePaged(qk.applications, opsApi.sellerApplications);
  return (
    <SectionScreen
      section="sellerApplications"
      title={t("sec.sellerApplications")}
      onRefresh={() => void q.refetch()}
      refreshing={q.isRefetching}
    >
      <Paged q={q} filter={(a) => OPEN.has(a.status)} render={(a) => <Application key={a.id} app={a} />} />
    </SectionScreen>
  );
}

function Application({ app }: { app: SellerApplication }) {
  const { t, code } = useT();
  const [rejecting, setRejecting] = useState(false);
  const approve = useAction(opsApi.approveApplication, [qk.applications, qk.dashboard]);
  const reject = useAction(opsApi.rejectApplication, [qk.applications, qk.dashboard]);
  const { done, total } = docsProvided(app.kyc);
  const reasons: { key: RejectReason; label: string }[] = [
    { key: "missingDocs", label: t("seller.reason.missingDocs") },
    { key: "nameMismatch", label: t("seller.reason.nameMismatch") },
    { key: "prohibited", label: t("seller.reason.prohibited") },
    { key: "other", label: t("seller.reason.other") },
  ];
  return (
    <Panel>
      <View style={{ flexDirection: "row", justifyContent: "space-between", alignItems: "center" }}>
        <Txt variant="title">{app.shopName ?? app.id.slice(0, 8)}</Txt>
        <Status label={code("seller.status.", app.status)} tone="amber" />
      </View>
      <Txt variant="caption" dim>
        {t("seller.applied", { date: kstStamp(app.submittedAt) })}
      </Txt>
      <Txt variant="caption">{t("seller.bizNo", { no: app.kyc.bizRegNoMasked })}</Txt>
      {app.kyc.salesRegNo ? (
        <Txt variant="caption">{t("seller.salesNo", { no: app.kyc.salesRegNo })}</Txt>
      ) : null}
      <Txt variant="caption" dim>
        {t("seller.docs", { done, total })}
      </Txt>
      {app.kyc.documents.map((d) => (
        <Status
          key={d.type}
          label={`${code("doc.", d.type)} · ${code("docStatus.", d.status)}`}
          tone={docTone(d.status)}
        />
      ))}
      {approve.isError ? <ErrorBox error={approve.error} /> : null}
      <View style={{ flexDirection: "row", gap: space.sm }}>
        <View style={{ flex: 1 }}>
          <AButton kind="o" label={t("seller.reject")} onPress={() => setRejecting(true)} />
        </View>
        <View style={{ flex: 1 }}>
          <AButton
            testID={`approve-${app.id}`}
            label={t("seller.approve")}
            busy={approve.isPending}
            onPress={() => approve.mutate([app.id])}
          />
        </View>
      </View>
      <ConfirmSheet<RejectReason>
        visible={rejecting}
        title={t("seller.rejectTitle")}
        confirmLabel={t("seller.reject")}
        options={reasons}
        textLabel={t("c.reasonRequired")}
        warn={t("seller.rejectHint")}
        onClose={() => setRejecting(false)}
        onConfirm={async ({ choice, text }) => {
          const label = reasons.find((r) => r.key === choice)?.label ?? "";
          await reject.mutateAsync([app.id, `${label}: ${text.trim()}`]);
        }}
      />
    </Panel>
  );
}
