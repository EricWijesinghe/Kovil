import { Badge, GlassCard, Txt, color, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { KycStatus, SellerApplication, SellerProfile } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { isoDate } from "./logic";
import { DocumentSlots } from "../onboarding/DocumentSlots";
import { showsDocumentSlots } from "../onboarding/slotModel";

// Local, not in logic.ts: logic.ts is shared by several lazy routes and must stay free of seller UI keys.
function kycKey(kyc: KycStatus): string {
  return `sellerMoney.kyc.${kyc}`;
}

/** Onboarding status: application state, per-document rejections (S-02), masked registration identifiers, KYC level and tier. */
export function ApplicationStatusCard({ application, profile, onDocumentsChanged, onReapply }: {
  application: SellerApplication | null; profile: SellerProfile | null;
  /** Reloads the application after a per-slot re-upload (S-02). */
  onDocumentsChanged?: () => void;
  onReapply?: () => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.stack}>
      <GlassCard strong>
        <Txt variant="bodyLg" style={styles.heading}>{t("sellerMoney.status.application")}</Txt>
        {application ? (
          <>
            <Badge label={t(`sellerMoney.status.applicationStatus.${application.status}`)} />
            <Txt variant="caption" dim>{t("sellerMoney.status.submitted", { date: isoDate(application.submittedAt) })}</Txt>
            {application.reviewNote ? <Txt variant="caption" dim>{application.reviewNote}</Txt> : null}
          </>
        ) : (
          <Txt dim>{t("sellerMoney.status.none")}</Txt>
        )}
      </GlassCard>
      {application && onDocumentsChanged && showsDocumentSlots(application) ? (
        <DocumentSlots application={application} onChanged={onDocumentsChanged} onReapply={onReapply} />
      ) : null}
      {profile ? (
        <GlassCard>
          <Row label={t("sellerMoney.status.businessNo")} value={profile.businessNoMasked} />
          <Row label={t("sellerMoney.status.salesRegNo")} value={profile.salesRegNoMasked ?? t("sellerMoney.status.notIssued")} />
          <Row label={t("sellerMoney.status.kyc")} value={t(kycKey(profile.kycStatus))} />
          <Row label={t("sellerMoney.status.tier")} value={profile.tier} />
        </GlassCard>
      ) : null}
    </View>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <View style={styles.row} accessibilityLabel={`${label} ${value}`}>
      <Txt variant="caption" dim>{label}</Txt>
      <Txt>{value}</Txt>
    </View>
  );
}

const styles = StyleSheet.create({
  stack: { gap: space.lg },
  heading: { fontWeight: "700", marginBottom: space.sm },
  row: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingVertical: space.xs, gap: space.md, borderBottomColor: color.textFaint, borderBottomWidth: StyleSheet.hairlineWidth },
});
