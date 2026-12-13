import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { createApiClient } from "../api/client";
import { errorMessage } from "../api/errors";
import { env } from "../api/instance";
import { createUserLookupApi } from "../api/userLookup";
import { atLeast } from "../auth/policy";
import { useSession } from "../auth/useSession";
import { t } from "../i18n/useT";
import { Button, Failed, Muted } from "../ui/primitives";

const lookupApi = createUserLookupApi(createApiClient(env, navigator.language));

/** 탈퇴 처리. Two steps so one stray click cannot withdraw a member. ADMIN and above only. */
export function WithdrawControl({ userId }: { userId: string }) {
  const me = useSession();
  const qc = useQueryClient();
  const [armed, setArmed] = useState(false);
  const withdraw = useMutation({
    mutationFn: () => lookupApi.withdraw(userId),
    onSuccess: () => {
      setArmed(false);
      void qc.invalidateQueries({ queryKey: ["support-view", userId] });
    },
  });

  if (me === undefined || me === null || !atLeast(me.role, "ADMIN")) return null;
  if (!armed) {
    return (
      <Button variant="danger" onClick={() => setArmed(true)}>
        {t("lookup.withdraw")}
      </Button>
    );
  }
  return (
    <section className="flex flex-col gap-2">
      <Muted>{t("lookup.withdrawWarning")}</Muted>
      <div className="flex gap-2">
        <Button variant="danger" disabled={withdraw.isPending} onClick={() => withdraw.mutate()}>
          {t("lookup.withdrawConfirm")}
        </Button>
        <Button variant="ghost" onClick={() => setArmed(false)}>
          {t("lookup.cancel")}
        </Button>
      </div>
      {withdraw.isError ? <Failed message={errorMessage(withdraw.error)} retryLabel={t("c.retry")} onRetry={() => withdraw.reset()} /> : null}
    </section>
  );
}
