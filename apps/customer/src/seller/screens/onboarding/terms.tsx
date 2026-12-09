import { Button, Failed, GlassCard, Icon, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { agreeSellerTerms, getSellerTerms } from "../../../api/sellerTerms";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { canAgree, NO_CLAUSES, TERMS_CLAUSES, toAgreement, type ClauseKey, type ClauseState } from "../../terms/logic";

/** S-03: first login after approval. Required clauses gate the seller center; the optional one is off by default. */
export default function SellerTermsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getSellerTerms, token);
  const [clauses, setClauses] = useState<ClauseState>(NO_CLAUSES);
  const [open, setOpen] = useState<ClauseKey | null>(null);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  if (state.status === "loading") return <Loading />;
  if (state.status === "error") return <Failed text={t("seller.terms.loadFailed")} retryLabel={t("seller.terms.retry")} onRetry={reload} />;
  const status = state.data;
  if (status.agreed) {
    router.replace("/(seller)/dashboard");
    return null;
  }

  const toggle = (key: ClauseKey) => setClauses((c) => ({ ...c, [key]: !c[key] }));

  const agree = async () => {
    if (!token || !canAgree(clauses)) return;
    setBusy(true);
    setFailed(false);
    try {
      await agreeSellerTerms(token, toAgreement(status, clauses));
      router.replace("/(seller)/dashboard");
    } catch {
      setFailed(true);
      setBusy(false);
    }
  };

  return (
    <Screen>
      <Txt variant="title" accessibilityRole="header">{t("seller.terms.title")}</Txt>
      <Txt dim>{t("seller.terms.subtitle")}</Txt>
      <GlassCard strong>
        {TERMS_CLAUSES.map(({ key }) => (
          <ClauseRow
            key={key}
            clauseKey={key}
            on={clauses[key]}
            expanded={open === key}
            onToggle={() => toggle(key)}
            onExpand={() => setOpen(open === key ? null : key)}
          />
        ))}
      </GlassCard>
      {failed ? <Txt variant="caption" tone={color.danger}>{t("seller.terms.saveFailed")}</Txt> : null}
      <Button label={t("seller.terms.agree")} onPress={agree} busy={busy} disabled={!canAgree(clauses)} />
    </Screen>
  );
}

function ClauseRow({ clauseKey, on, expanded, onToggle, onExpand }: {
  clauseKey: ClauseKey;
  on: boolean;
  expanded: boolean;
  onToggle: () => void;
  onExpand: () => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.clause}>
      <View style={styles.line}>
        <Press onPress={onToggle} accessibilityRole="checkbox" accessibilityState={{ checked: on }} style={styles.check}>
          <View style={[styles.box, on ? styles.boxOn : null]}>
            {on ? <Icon name="check" size={14} color={color.light.bg} /> : null}
          </View>
          <Txt style={styles.label}>{t(`seller.terms.clauses.${clauseKey}`)}</Txt>
        </Press>
        <Press onPress={onExpand} accessibilityRole="button" accessibilityState={{ expanded }}>
          <Txt variant="caption" dim>{t("seller.terms.view")}</Txt>
        </Press>
      </View>
      {expanded ? <Txt variant="caption" dim>{t(`seller.terms.body.${clauseKey}`)}</Txt> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  clause: { gap: space.xs, paddingVertical: space.xs },
  line: { flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: space.sm },
  check: { flexDirection: "row", alignItems: "center", gap: space.sm, flex: 1 },
  box: { width: 22, height: 22, borderRadius: 4, borderWidth: 1, borderColor: color.textDim, alignItems: "center", justifyContent: "center" },
  boxOn: { backgroundColor: color.brand.bg, borderColor: color.brand.bg },
  label: { flex: 1 },
});
