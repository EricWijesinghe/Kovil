import { Button, Failed, GlassCard, Loading, Screen, Txt, color, space } from "@kovil/ui";
import { Redirect, router } from "expo-router";
import { StyleSheet, View } from "react-native";
import type { SellerDocType, SellerDocumentView } from "../../../api/sellerMoney";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { loadRejection, type RejectionState } from "../../terms/useApplicantState";

const DOC_TYPES: readonly SellerDocType[] = ["BUSINESS_REG", "SALES_REG"];

/** Reapply path: opens the wizard in reapply mode, optionally on the documents step. */
const reapplyTo = (step?: "documents") => ({
  pathname: "/(seller)/onboarding/status" as const,
  params: step ? { reapply: "1", step } : { reapply: "1" },
});

/**
 * Rejected application: the reviewer's reason in red, each document with its own reason in red, and
 * the two ways forward (fix documents, or apply again). Reached only for REJECTED applications.
 */
export default function SellerRejectedScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(loadRejection, token);
  if (state.status === "ready" && state.data.application?.status !== "REJECTED") {
    return <Redirect href="/(seller)/onboarding/status" />;
  }
  return (
    <Screen>
      <Txt variant="title">{t("sellerRejected.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <Failed
          text={t("sellerRejected.loadFailed")}
          retryLabel={t("sellerRejected.retry")}
          onRetry={reload}
        />
      ) : null}
      {state.status === "ready" ? <RejectionPanel data={state.data} /> : null}
    </Screen>
  );
}

function RejectionPanel({ data }: { data: RejectionState }) {
  const { t } = useT();
  return (
    <View style={styles.stack}>
      <GlassCard>
        <Txt variant="bodyLg" tone={color.danger}>
          {t("sellerRejected.reasonLabel")}
        </Txt>
        <Txt tone={color.danger}>{data.application?.reviewNote ?? t("sellerRejected.noReason")}</Txt>
      </GlassCard>
      <GlassCard>
        <Txt variant="bodyLg">{t("sellerRejected.docsTitle")}</Txt>
        {DOC_TYPES.map((docType) => (
          <DocumentLine
            key={docType}
            docType={docType}
            doc={data.documents.find((d) => d.docType === docType) ?? null}
          />
        ))}
      </GlassCard>
      <Button
        label={t("sellerRejected.fixDocuments")}
        kind="glass"
        onPress={() => router.push(reapplyTo("documents"))}
      />
      <Button label={t("sellerRejected.reapply")} onPress={() => router.push(reapplyTo())} />
    </View>
  );
}

function DocumentLine({ docType, doc }: { docType: SellerDocType; doc: SellerDocumentView | null }) {
  const { t } = useT();
  const label = t(`sellerRejected.docType.${docType}`);
  if (doc?.rejectReason) {
    return (
      <View style={styles.row} accessibilityLabel={`${label} ${doc.rejectReason}`}>
        <Txt variant="caption">{label}</Txt>
        <Txt variant="caption" tone={color.danger}>
          {doc.rejectReason}
        </Txt>
      </View>
    );
  }
  return (
    <View style={styles.row}>
      <Txt variant="caption">{label}</Txt>
      <Txt variant="caption" dim>
        {doc ? t("sellerRejected.docOnFile") : t("sellerRejected.docMissing")}
      </Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: space.lg },
  row: {
    flexDirection: "row",
    justifyContent: "space-between",
    alignItems: "center",
    gap: space.md,
    paddingVertical: space.xs,
  },
});
