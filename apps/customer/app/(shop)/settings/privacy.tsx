import { Badge, Button, Failed, GlassCard, Loading, Press, Screen, Txt, color } from "@kovil/ui";
import { router } from "expo-router";
import { Ionicons } from "@expo/vector-icons";
import { useCallback, useEffect, useState } from "react";
import { Linking } from "react-native";
import { API_BASE_URL } from "../../../src/api/config";
import { listMyConsents, setMarketingConsent } from "../../../src/api/commerce";
import type { Consent } from "../../../src/api/commerceTypes";
import { latestMarketingConsent, marketingStamp, noticeVersion } from "../../../src/notifications/prefs";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { DeleteAccountSection } from "../../../src/privacy/DeleteAccountSection";
import { getConsentStatus, acceptDocuments, getDataExport, requestDataExport, type ConsentStatus, type ExportView } from "../../../src/privacy/privacyApi";
import { pendingRequired, requiredDocumentIds, webPageFor } from "../../../src/privacy/privacyModel";

const WEB_ORIGIN = (process.env.EXPO_PUBLIC_WEB_ORIGIN ?? "").replace(/\/+$/, "");
const DOC_LABEL: Record<string, string> = { TERMS: "privacy.doc.terms", PRIVACY_POLICY: "privacy.doc.privacy", MARKETING: "privacy.doc.marketing" };

type Data = { consent: ConsentStatus; marketing: Consent[] };
type LoadState = { status: "loading" } | { status: "error" } | { status: "ready"; data: Data };

/** PIPA self-service: document versions and re-consent, marketing consent, data export, account deletion. */
export default function PrivacyCenterScreen() {
  const { t } = useT();
  const { token, end } = useSession();
  const [state, setState] = useState<LoadState>({ status: "loading" });
  const [busy, setBusy] = useState(false);
  const [exportView, setExportView] = useState<ExportView | null>(null);
  const [exportError, setExportError] = useState<string | null>(null);

  const load = useCallback(() => {
    if (!token) return;
    setState({ status: "loading" });
    Promise.all([getConsentStatus(token), listMyConsents(token)])
      .then(([consent, res]) => setState({ status: "ready", data: { consent, marketing: res.items } }))
      .catch(() => setState({ status: "error" }));
  }, [token]);
  useEffect(load, [load]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error" || !token) {
    return <Screen><Failed text={t("privacy.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  }
  const { consent, marketing } = state.data;
  const missing = pendingRequired(consent);
  const marketingNow = latestMarketingConsent(marketing);
  const granted = !!marketingNow && !marketingNow.withdrawnAt;
  const stamp = marketingStamp(marketingNow);

  const run = (fn: () => Promise<void>) => {
    setBusy(true);
    fn().catch(() => setState({ status: "error" })).finally(() => setBusy(false));
  };

  const accept = () => run(async () => {
    const next = await acceptDocuments(token, requiredDocumentIds(consent));
    setState({ status: "ready", data: { ...state.data, consent: next } });
  });

  const toggleMarketing = () => run(async () => {
    await setMarketingConsent(token, !granted, noticeVersion(marketing));
    setState({ status: "ready", data: { ...state.data, marketing: (await listMyConsents(token)).items } });
  });

  const exportData = () => {
    setExportError(null);
    setBusy(true);
    requestDataExport(token)
      .then(setExportView)
      .catch((err: { status?: number }) => setExportError(err.status === 409 ? "privacy.export.inProgress" : "privacy.errorGeneric"))
      .finally(() => setBusy(false));
  };

  const refreshExport = () => {
    if (!exportView) return;
    run(async () => setExportView(await getDataExport(token, exportView.id)));
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("notify.back")}>
        <Ionicons name="chevron-back" size={24} color={color.text} />
      </Press>
      <Txt variant="title">{t("privacy.title")}</Txt>

      {missing.length > 0 ? (
        <GlassCard>
          <Txt variant="bodyLg">{t("privacy.reconsent.title")}</Txt>
          <Txt variant="caption" dim>{t("privacy.reconsent.body")}</Txt>
          <Button label={t("privacy.reconsent.accept")} busy={busy} onPress={accept} />
        </GlassCard>
      ) : null}

      <Txt variant="bodyLg">{t("privacy.documents.title")}</Txt>
      <GlassCard>
        {consent.documents.map((d) => {
          const page = webPageFor(d.kind);
          return (
            <Press
              key={d.documentId}
              accessibilityRole="button"
              accessibilityLabel={t("privacy.documents.open", { name: t(DOC_LABEL[d.kind] ?? "privacy.doc.other") })}
              onPress={page && WEB_ORIGIN ? () => void Linking.openURL(`${WEB_ORIGIN}/legal/${page}`) : undefined}
            >
              <Txt>{t(DOC_LABEL[d.kind] ?? "privacy.doc.other")} · v{d.version}</Txt>
              <Badge label={t(d.accepted ? "privacy.documents.accepted" : "privacy.documents.notAccepted")} tone={d.accepted ? color.trust.text : color.danger} />
            </Press>
          );
        })}
      </GlassCard>

      <Txt variant="bodyLg">{t("privacy.marketing.title")}</Txt>
      <GlassCard>
        <Txt variant="caption" dim>{t("privacy.marketing.explain")}</Txt>
        {stamp ? (
          <Txt variant="caption" dim>
            {t(stamp.kind === "granted" ? "privacy.marketing.grantedAt" : "privacy.marketing.withdrawnAt", { date: stamp.at.slice(0, 10) })}
          </Txt>
        ) : null}
        <Button
          label={t(granted ? "privacy.marketing.withdraw" : "privacy.marketing.grant")}
          kind="glass"
          busy={busy}
          onPress={toggleMarketing}
        />
      </GlassCard>

      <Txt variant="bodyLg">{t("privacy.export.title")}</Txt>
      <GlassCard>
        <Txt variant="caption" dim>{t("privacy.export.explain")}</Txt>
        {exportError ? <Txt variant="caption" tone={color.danger}>{t(exportError)}</Txt> : null}
        {exportView ? <Txt variant="caption">{t("privacy.export.status", { status: exportView.status })}</Txt> : null}
        {exportView?.downloadUrl && API_BASE_URL ? (
          <Button label={t("privacy.export.download")} kind="glass" onPress={() => void Linking.openURL(`${API_BASE_URL}${exportView.downloadUrl}`)} />
        ) : null}
        {exportView && !exportView.downloadUrl ? (
          <Button label={t("privacy.export.refresh")} kind="glass" busy={busy} onPress={refreshExport} />
        ) : null}
        {!exportView ? <Button label={t("privacy.export.request")} kind="glass" busy={busy} onPress={exportData} /> : null}
      </GlassCard>

      <DeleteAccountSection token={token} onDeleted={end} />
    </Screen>
  );
}
