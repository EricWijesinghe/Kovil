import { Button, Chip, Failed, GlassCard, Loading, Screen, Txt, color, space } from "@kovil/ui";
import { Redirect, router } from "expo-router";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { ApiError } from "../../../api/client";
import { agreeSellerTerms, getSellerTerms } from "../../../api/sellerTerms";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";

/**
 * Approved-state gate (S-03): the seller agrees to the terms and the fee notice before the first
 * seller-center screen. Both boxes must be ticked; the server re-checks the versions shown here.
 */
export default function SellerTermsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getSellerTerms, token);
  const [terms, setTerms] = useState(false);
  const [fees, setFees] = useState(false);
  const [busy, setBusy] = useState(false);
  const [errorKey, setErrorKey] = useState<string | null>(null);

  const agree = async (versions: { termsVersion: string; feeNoticeVersion: string }) => {
    if (!token) return;
    setBusy(true);
    setErrorKey(null);
    try {
      await agreeSellerTerms(token, versions);
      router.replace("/(seller)/dashboard");
    } catch (e) {
      const stale = e instanceof ApiError && e.code === "SELLER_TERMS_STALE";
      setErrorKey(stale ? "sellerTerms.stale" : "sellerTerms.agreeFailed");
      if (stale) reload();
    } finally {
      setBusy(false);
    }
  };

  if (state.status === "ready" && state.data.agreed) return <Redirect href="/(seller)/dashboard" />;
  return (
    <Screen>
      <Txt variant="title">{t("sellerTerms.approvedTitle")}</Txt>
      <Txt dim>{t("sellerTerms.intro")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <Failed text={t("sellerTerms.loadFailed")} retryLabel={t("sellerTerms.retry")} onRetry={reload} />
      ) : null}
      {state.status === "ready" ? (
        <GlassCard>
          <Chip
            label={t("sellerTerms.termsLabel", { version: state.data.termsVersion })}
            icon={terms ? "checkbox" : "square-outline"}
            selected={terms}
            onPress={() => setTerms((v) => !v)}
          />
          <Chip
            label={t("sellerTerms.feesLabel", { version: state.data.feeNoticeVersion })}
            icon={fees ? "checkbox" : "square-outline"}
            selected={fees}
            onPress={() => setFees((v) => !v)}
          />
          <Txt variant="caption" dim>
            {t("sellerTerms.feeNotice")}
          </Txt>
          {errorKey ? (
            <Txt variant="caption" tone={color.danger}>
              {t(errorKey)}
            </Txt>
          ) : null}
          <View style={styles.actions}>
            <Button
              label={t("sellerTerms.agree")}
              busy={busy}
              disabled={!terms || !fees}
              onPress={() =>
                agree({
                  termsVersion: state.data.termsVersion,
                  feeNoticeVersion: state.data.feeNoticeVersion,
                })
              }
            />
          </View>
        </GlassCard>
      ) : null}
    </Screen>
  );
}

const styles = StyleSheet.create({
  actions: { marginTop: space.sm },
});
