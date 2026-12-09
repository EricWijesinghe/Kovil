import { Button, Failed, GlassCard, ListSkeleton, Screen, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { getWithdrawal, requestWithdrawal, type WithdrawalView } from "../../../api/sellerWithdrawal";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import {
  blockersOf,
  canSubmitWithdrawal,
  filedBodyKey,
  filedTitleKey,
  formatWithdrawalDate,
  runWithdrawalRequest,
} from "../../withdraw/logic";

/** Seller leave-the-platform request (S-35). Blocked while orders, claims or settlement holds are open. */
export default function WithdrawScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getWithdrawal, token);
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [confirming, setConfirming] = useState(false);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    if (!token) return;
    setBusy(true);
    const result = await runWithdrawalRequest(() => requestWithdrawal(token));
    setBusy(false);
    setConfirming(false);
    if (result.ok) {
      setErrorKey(null);
      reload();
    } else setErrorKey(result.errorKey);
  };

  if (state.status === "loading") return <Screen><ListSkeleton rows={3} /></Screen>;
  if (state.status === "error") {
    return (
      <Screen>
        <Failed text={t("sellerWithdraw.loadFailed")} retryLabel={t("sellerWithdraw.retry")} onRetry={reload} />
      </Screen>
    );
  }
  return (
    <Screen>
      <WithdrawalBody
        view={state.data}
        locale={locale}
        busy={busy}
        confirming={confirming}
        errorKey={errorKey}
        onAsk={() => setConfirming(true)}
        onCancel={() => setConfirming(false)}
        onSubmit={submit}
      />
    </Screen>
  );
}

interface BodyProps {
  view: WithdrawalView;
  locale: string;
  busy: boolean;
  confirming: boolean;
  errorKey: string | null;
  onAsk: () => void;
  onCancel: () => void;
  onSubmit: () => void;
}

function WithdrawalBody({ view, locale, busy, confirming, errorKey, onAsk, onCancel, onSubmit }: BodyProps) {
  const { t } = useT();
  const blockers = blockersOf(view);
  const filed = view.status !== "ACTIVE";
  return (
    <SellerFadeIn>
      <Txt variant="title">{t("sellerWithdraw.title")}</Txt>
      <GlassCard strong>
        <Txt variant="bodyLg">{t(filedTitleKey(view.status))}</Txt>
        {filed ? (
          <Txt variant="caption" dim>{t(filedBodyKey(view.status), { date: formatWithdrawalDate(view.requestedAt, locale) })}</Txt>
        ) : (
          <>
            <Txt variant="caption" dim>{t("sellerWithdraw.checkHint")}</Txt>
            {blockers.length === 0 ? (
              <Txt variant="caption">{t("sellerWithdraw.clear")}</Txt>
            ) : (
              blockers.map((b) => (
                <Txt key={b.kind} variant="caption" tone={color.danger}>
                  {t(`sellerWithdraw.blockers.${b.kind}`, { count: b.count })}
                </Txt>
              ))
            )}
          </>
        )}
      </GlassCard>
      {errorKey ? <Txt variant="caption" tone={color.danger}>{t(errorKey)}</Txt> : null}
      {confirming ? (
        <GlassCard>
          <Txt variant="bodyLg">{t("sellerWithdraw.confirm.title")}</Txt>
          <Txt variant="caption" dim>{t("sellerWithdraw.confirm.body")}</Txt>
          <Button label={t("sellerWithdraw.confirm.yes")} kind="danger" busy={busy} onPress={onSubmit} />
          <Button label={t("sellerWithdraw.confirm.no")} kind="glass" disabled={busy} onPress={onCancel} />
        </GlassCard>
      ) : (
        <Button
          label={t("sellerWithdraw.submit")}
          disabled={!canSubmitWithdrawal(view)}
          onPress={onAsk}
        />
      )}
    </SellerFadeIn>
  );
}
