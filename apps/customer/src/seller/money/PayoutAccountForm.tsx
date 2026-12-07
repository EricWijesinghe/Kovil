import { Button, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import { setPayoutAccount, type PayoutAccount } from "../../api/sellerMoney";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { isoDate, normalizePayoutDraft, validatePayoutDraft, type PayoutDraftError } from "./logic";

/** Payout account form. The full account number is write-only; only the server's masked value is ever shown. */
export function PayoutAccountForm({ current, onSaved }: { current: PayoutAccount | undefined; onSaved: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const [bankCode, setBankCode] = useState("");
  const [accountNo, setAccountNo] = useState("");
  const [errors, setErrors] = useState<PayoutDraftError[]>([]);
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const save = async () => {
    const problems = validatePayoutDraft({ bankCode, accountNo });
    setErrors(problems);
    setFailed(false);
    if (problems.length > 0 || !token) return;
    setBusy(true);
    try {
      await setPayoutAccount(token, normalizePayoutDraft({ bankCode, accountNo }));
      setAccountNo("");
      onSaved();
    } catch {
      setFailed(true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={styles.stack}>
      {current?.maskedAccount ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("sellerMoney.account.current")}</Txt>
          <Txt variant="bodyLg">{current.bankCode} · {current.maskedAccount}</Txt>
          {current.holdEndsAt ? <Txt variant="caption" dim>{t("sellerMoney.account.holdEnds", { date: isoDate(current.holdEndsAt) })}</Txt> : null}
        </GlassCard>
      ) : (
        <Txt variant="caption" dim>{t("sellerMoney.account.none")}</Txt>
      )}
      <GlassCard strong>
        <Field label={t("sellerMoney.account.bank")} value={bankCode} keyboardType="number-pad" maxLength={3}
          onChangeText={setBankCode} error={errorText(t, errors, "bankCodeInvalid")} />
        <Field label={t("sellerMoney.account.number")} value={accountNo} keyboardType="number-pad"
          onChangeText={setAccountNo} error={errorText(t, errors, "accountInvalid")} />
        <Txt variant="caption" dim>{t("sellerMoney.account.hint")}</Txt>
      </GlassCard>
      {failed ? <Txt variant="caption" tone={color.danger}>{t("sellerMoney.account.error.saveFailed")}</Txt> : null}
      <Button label={t("sellerMoney.account.save")} onPress={save} busy={busy} />
    </View>
  );
}

function errorText(t: (key: string) => string, errors: PayoutDraftError[], code: PayoutDraftError): string | undefined {
  return errors.includes(code) ? t(`sellerMoney.account.error.${code}`) : undefined;
}

const styles = StyleSheet.create({
  stack: { gap: space.lg },
});
