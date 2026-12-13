import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useAuth } from "../auth";
import { useT } from "../i18n";
import { Button } from "../ui/Button";
import { PageFrame } from "../ui/PageFrame";
import { Panel } from "../ui/Panel";
import { StatusDot } from "../ui/StatusDot";
import { getWithdrawal, requestWithdrawal, type WithdrawalView } from "./storeApi";
import { StoreTabs } from "./StoreTabs";
import { canSubmitWithdrawal, withdrawalBlockers } from "./withdrawalRules";

export function WithdrawScreen() {
  const { t } = useT();
  const { session } = useAuth();
  const queryClient = useQueryClient();
  const key = ["seller", "withdrawal", session?.me.id];
  const view = useQuery({ queryKey: key, queryFn: () => getWithdrawal(session!), enabled: session !== null });
  const submit = useMutation({
    mutationFn: () => requestWithdrawal(session!),
    onSuccess: (next: WithdrawalView) => queryClient.setQueryData(key, next),
  });

  const data = view.data;
  const blockers = data === undefined ? [] : withdrawalBlockers(data);

  return (
    <PageFrame title={t("withdraw.title")}>
      <StoreTabs active="withdraw" />
      {view.isError && (
        <div role="alert" className="mb-3.5 flex items-center gap-3 text-sm text-red-600">
          {t("withdraw.loadError")}
          <Button variant="outline" size="sm" onClick={() => void view.refetch()}>
            {t("withdraw.retry")}
          </Button>
        </div>
      )}
      {view.isPending && <p className="text-sm text-dim">{t("withdraw.loading")}</p>}
      {data !== undefined && data.status === "REQUESTED" && (
        <Panel>
          <StatusDot tone="amber">{t("withdraw.requestedState")}</StatusDot>
          {data.requestedAt !== null && <p className="mt-2 text-sm">{t("withdraw.requestedAt", { date: data.requestedAt.slice(0, 10) })}</p>}
        </Panel>
      )}
      {data !== undefined && data.status === "ACTIVE" && (
        <Panel title={t("withdraw.checkTitle")}>
          <ul className="flex flex-col gap-2">
            <CheckRow label={t("withdraw.openOrders")} count={data.openOrders} />
            <CheckRow label={t("withdraw.openClaims")} count={data.openClaims} />
            <CheckRow label={t("withdraw.openSettlement")} count={data.openSettlementHolds} />
          </ul>
          <p className="mt-3 text-sm text-dim">{blockers.length === 0 ? t("withdraw.readyNote") : t("withdraw.blockedNote")}</p>
          <p className="mt-2 text-sm text-dim">{t("withdraw.hideNote")}</p>
          <div className="mt-4 flex items-center gap-3">
            <Button disabled={!canSubmitWithdrawal(data) || submit.isPending} onClick={() => submit.mutate()}>
              {t("withdraw.submit")}
            </Button>
            {submit.isError && (
              <span role="alert" className="text-sm text-red-600">
                {t("withdraw.submitError")}
              </span>
            )}
          </div>
        </Panel>
      )}
    </PageFrame>
  );
}

function CheckRow({ label, count }: { readonly label: string; readonly count: number }) {
  const { t } = useT();
  const ok = count === 0;
  return (
    <li className="flex items-center justify-between rounded-lg border border-rule px-3 py-2.5 text-sm">
      <span>{label}</span>
      <StatusDot tone={ok ? "green" : "amber"}>{ok ? t("withdraw.none") : t("withdraw.count", { count })}</StatusDot>
    </li>
  );
}
