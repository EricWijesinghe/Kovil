import { Button, Failed, GlassCard, ListSkeleton, Screen, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { getWithdrawal, requestWithdrawal, type WithdrawalView } from "../../../api/sellerWithdrawal";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";
import { SellerFadeIn } from "../../money/SellerFadeIn";
import { blockersOf, canSubmitWithdrawal, runWithdrawalRequest } from "../../withdraw/logic";

/** Seller leave-the-platform request (S-35). Blocked while orders, claims or settlement holds are open. */
export default function WithdrawScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getWithdrawal, token);
  const [errorKey, setErrorKey] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submit = async () => {
    if (!token) return;
    setBusy(true);
    const result = await runWithdrawalRequest(() => requestWithdrawal(token));
    setBusy(false);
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
  return <Screen><WithdrawalBody view={state.data} busy={busy} errorKey={errorKey} onSubmit={submit} /></Screen>;
}

interface BodyProps {
  view: WithdrawalView;
  busy: boolean;
  errorKey: string | null;
  onSubmit: () => void;
}

function WithdrawalBody({ view, busy, errorKey, onSubmit }: BodyProps) {
  const { t } = useT();
  const blockers = blockersOf(view);
  const requested = view.status === "REQUESTED";
  return (
    <SellerFadeIn>
      <Txt variant="title">{t("sellerWithdraw.title")}</Txt>
      <GlassCard strong>
        <Txt variant="bodyLg">{t(requested ? "sellerWithdraw.requestedTitle" : "sellerWithdraw.checkTitle")}</Txt>
        {requested ? (
          <Txt variant="caption" dim>{t("sellerWithdraw.requestedBody", { date: formatDate(view.requestedAt) })}</Txt>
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
      <Button
        label={t("sellerWithdraw.submit")}
        disabled={!canSubmitWithdrawal(view)}
        busy={busy}
        onPress={onSubmit}
      />
    </SellerFadeIn>
  );
}

function formatDate(iso: string | null): string {
  return iso ? new Date(iso).toLocaleDateString() : "";
}
