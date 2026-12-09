import { Badge, Button, Chip, Empty, Failed, Field, GlassCard, Loading, Price, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useState } from "react";
import { View } from "react-native";
import { listTelecom, type TelecomApplicant, type TelecomArcStatus, type TelecomListing } from "../../../src/api/telecom";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import {
  ARC_CHOICES,
  VISA_CHOICES,
  activationBucket,
  dataGb,
  parseStayDays,
  reasonKey,
  sortForCompare,
} from "../../../src/telecom/telecomMath";

/** USIM and eSIM compare. Partner-fulfilled: KOVIL does not sell or resell the line. */
export default function TelecomCompareScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [visa, setVisa] = useState<string>(VISA_CHOICES[0]);
  const [arc, setArc] = useState<TelecomArcStatus>("NONE");
  const [stayRaw, setStayRaw] = useState("");
  const [applicant, setApplicant] = useState<TelecomApplicant | null>(null);
  const [listings, setListings] = useState<TelecomListing[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);
  const stayDays = parseStayDays(stayRaw);

  const compare = () => {
    if (!token || stayDays === null) return;
    const next: TelecomApplicant = { visaType: visa, stayDays, arcStatus: arc };
    setApplicant(next);
    setFailed(false);
    setBusy(true);
    listTelecom(token, next)
      .then((rows) => setListings(sortForCompare(rows)))
      .catch(() => setFailed(true))
      .finally(() => setBusy(false));
  };

  const choose = (listing: TelecomListing) => {
    if (!applicant) return;
    router.push({
      pathname: "/telecom/order",
      params: { listingId: listing.id, visaType: applicant.visaType, stayDays: String(applicant.stayDays), arcStatus: applicant.arcStatus },
    });
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("telecom.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("telecom.title")}</Txt>
      <Txt variant="caption" dim>{t("telecom.intro")}</Txt>

      <GlassCard>
        <Txt variant="bodyLg">{t("telecom.visa")}</Txt>
        <View style={styles.row}>
          {VISA_CHOICES.map((code) => (
            <Chip key={code} label={code} selected={visa === code} onPress={() => setVisa(code)} />
          ))}
        </View>
        <Txt variant="bodyLg">{t("telecom.arc")}</Txt>
        <View style={styles.row}>
          {ARC_CHOICES.map((code) => (
            <Chip key={code} label={t(`telecom.arc.${code}`)} selected={arc === code} onPress={() => setArc(code)} />
          ))}
        </View>
        <Field
          label={t("telecom.stay")}
          keyboardType="number-pad"
          value={stayRaw}
          onChangeText={setStayRaw}
          error={stayRaw && stayDays === null ? t("telecom.stayHint") : undefined}
          accessibilityLabel={t("telecom.stay")}
        />
        <Button label={t("telecom.compare")} onPress={compare} busy={busy} disabled={stayDays === null || !token} />
      </GlassCard>

      {failed ? <Failed text={t("telecom.loadFailed")} retryLabel={t("telecom.retry")} onRetry={compare} /> : null}
      {busy && !listings ? <Loading /> : null}
      {listings && listings.length === 0 ? <Empty text={t("telecom.empty")} /> : null}
      {listings?.map((l) => (
        <GlassCard key={l.id}>
          <Txt variant="caption" dim>{t("telecom.partner", { name: l.partnerName })}</Txt>
          <Txt variant="bodyLg">{l.title}</Txt>
          <Price krw={l.priceKrw} />
          <View style={styles.row}>
            <Badge label={l.productKind} />
            <Txt variant="caption">{dataLabel(l.dataMb, t)}</Txt>
            <Txt variant="caption">{t("telecom.validity", { days: l.validityDays })}</Txt>
            <Txt variant="caption">{t(`telecom.activation.${activationBucket(l.activationMinutes)}`)}</Txt>
          </View>
          {l.eligible === false ? (
            <Txt variant="caption" tone={color.warning.bg}>
              {t("telecom.notEligible", { reasons: (l.ineligibleReasons ?? []).map((r) => t(reasonKey(r))).join(", ") })}
            </Txt>
          ) : null}
          <Button label={t("telecom.choose")} onPress={() => choose(l)} disabled={l.eligible !== true} />
        </GlassCard>
      ))}

      <Txt variant="caption" faint>{t("telecom.disclaimer")}</Txt>
    </Screen>
  );
}

function dataLabel(dataMb: number | null, t: (key: string, args?: Record<string, string | number>) => string): string {
  const gb = dataGb(dataMb);
  return gb === null ? t("telecom.data.unlimited") : t("telecom.data.gb", { gb });
}

const styles = {
  row: { flexDirection: "row" as const, flexWrap: "wrap" as const, gap: space.sm, alignItems: "center" as const },
};
