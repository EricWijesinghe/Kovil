import { Button, Failed, GlassCard, Loading, Price, Press, Screen, Txt, color } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useEffect, useState } from "react";
import {
  listTelecom,
  placeTelecomOrder,
  type TelecomApplicant,
  type TelecomArcStatus,
  type TelecomListing,
  type TelecomOrder,
} from "../../../src/api/telecom";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { reasonKey } from "../../../src/telecom/telecomMath";

/** Order flow for one partner listing. Re-checks eligibility on the server; handoff goes to the partner. */
export default function TelecomOrderScreen() {
  const { t } = useT();
  const { token } = useSession();
  const params = useLocalSearchParams<{
    listingId: string;
    visaType: string;
    stayDays: string;
    arcStatus: TelecomArcStatus;
  }>();
  const applicant: TelecomApplicant = {
    visaType: String(params.visaType ?? ""),
    stayDays: Number(params.stayDays ?? 0),
    arcStatus: params.arcStatus ?? "NONE",
  };
  const [listing, setListing] = useState<TelecomListing | null>(null);
  const [order, setOrder] = useState<TelecomOrder | null>(null);
  const [failed, setFailed] = useState(false);
  const [busy, setBusy] = useState(false);

  const load = () => {
    if (!token) return setFailed(true);
    setFailed(false);
    listTelecom(token, applicant)
      .then((rows) => setListing(rows.find((r) => r.id === params.listingId) ?? null))
      .catch(() => setFailed(true));
  };
  useEffect(load, [token]);

  const place = () => {
    if (!token || !listing) return;
    setBusy(true);
    placeTelecomOrder(token, listing.id, applicant)
      .then(setOrder)
      .catch(() => setFailed(true))
      .finally(() => setBusy(false));
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("telecom.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("telecom.order.title")}</Txt>
      {failed ? <Failed text={t("telecom.order.loadFailed")} retryLabel={t("telecom.retry")} onRetry={load} /> : null}
      {!listing && !failed ? <Loading /> : null}
      {listing ? (
        <GlassCard strong>
          <Txt variant="caption" dim>{t("telecom.partner", { name: listing.partnerName })}</Txt>
          <Txt variant="bodyLg">{listing.title}</Txt>
          <Price krw={listing.priceKrw} />
          {listing.eligible === false ? (
            <Txt variant="caption" tone={color.warning.bg}>
              {(listing.ineligibleReasons ?? []).map((r) => t(reasonKey(r))).join(", ")}
            </Txt>
          ) : null}
          {order ? (
            <Txt variant="bodyLg">{t(`telecom.order.status.${order.status}`)}</Txt>
          ) : (
            <Button label={t("telecom.order.place")} onPress={place} busy={busy} disabled={listing.eligible !== true} />
          )}
        </GlassCard>
      ) : null}
      <Txt variant="caption" faint>{t("telecom.order.notice")}</Txt>
    </Screen>
  );
}
