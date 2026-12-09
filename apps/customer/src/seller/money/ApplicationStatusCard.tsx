import { Badge, Button, GlassCard, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import type { KycStatus, SellerApplication, SellerProfile } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { isoDate } from "./logic";

// Local, not in logic.ts: logic.ts is shared by several lazy routes and must stay free of seller UI keys.
function kycKey(kyc: KycStatus): string {
  return `sellerMoney.kyc.${kyc}`;
}

/** Onboarding status: application state, masked registration identifiers, KYC level and tier. */
export function ApplicationStatusCard({ application, profile }: {
  application: SellerApplication | null; profile: SellerProfile | null;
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
            {application.status === "REJECTED" ? (
              <>
                <Txt variant="caption" tone={color.danger}>{application.reviewNote ?? t("sellerRejected.noReason")}</Txt>
                <Button label={t("sellerRejected.open")} onPress={() => router.push("/(seller)/onboarding/rejected")} />
              </>
            ) : application.reviewNote ? <Txt variant="caption" dim>{application.reviewNote}</Txt> : null}
          </>
        ) : (
          <Txt dim>{t("sellerMoney.status.none")}</Txt>
        )}
      </GlassCard>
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
