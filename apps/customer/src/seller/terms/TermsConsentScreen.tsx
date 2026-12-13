import { Ionicons } from "@expo/vector-icons";
import { Button, Press, Screen, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { acceptTermsConsent } from "./termsApi";
import { EMPTY_CHECKS, TERMS_ROWS, requiredChecked, toggleCheck, type TermsChecks } from "./termsModel";

/** Prototype s-approved: seller terms and fee notice, then today's to-dos. Required rows gate the button. */
export function TermsConsentScreen({ termsVersion, onAccepted }: { readonly termsVersion: string; readonly onAccepted: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [checks, setChecks] = useState<TermsChecks>(EMPTY_CHECKS);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);
  const ready = requiredChecked(checks);

  const accept = async () => {
    if (!token || !ready) return;
    setBusy(true);
    setFailed(false);
    try {
      await acceptTermsConsent(token, termsVersion);
      onAccepted();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <Screen>
      <Txt variant="title" accessibilityRole="header">{t("sellerMode.terms.title")}</Txt>
      <Txt dim>{t("sellerMode.terms.subtitle")}</Txt>
      <View style={styles.panel}>
        {TERMS_ROWS.map((row) => (
          <Press
            key={row.key}
            onPress={() => setChecks((c) => toggleCheck(c, row.key))}
            accessibilityRole="checkbox"
            accessibilityLabel={t(`sellerMode.terms.rows.${row.key}`)}
            accessibilityState={{ checked: checks[row.key] }}
            style={styles.row}
          >
            <Ionicons name={checks[row.key] ? "checkbox" : "square-outline"} size={22} color={checks[row.key] ? color.ink : color.textDim} />
            <Txt variant="body" style={styles.label}>{t(`sellerMode.terms.rows.${row.key}`)}</Txt>
          </Press>
        ))}
      </View>
      {!ready ? <Txt variant="caption" dim>{t("sellerMode.terms.requiredHint")}</Txt> : null}
      {failed ? <Txt variant="caption" tone={color.danger}>{t("sellerMode.terms.saveFailed")}</Txt> : null}
      <Button label={t("sellerMode.terms.start")} onPress={accept} disabled={!ready} busy={busy} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  panel: { borderWidth: 1, borderColor: color.line, borderRadius: 12, backgroundColor: color.light.bg },
  row: { flexDirection: "row", alignItems: "flex-start", gap: space.sm, padding: space.md },
  label: { flex: 1 },
});
